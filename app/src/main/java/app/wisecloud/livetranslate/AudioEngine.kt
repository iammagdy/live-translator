package app.wisecloud.livetranslate

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import kotlin.math.sqrt

/**
 * Mic capture: 16-bit PCM, 16 kHz, mono — exactly what Live Translate wants.
 * Playback: 16-bit PCM, 24 kHz, mono — exactly what it returns.
 * Chunks of 100 ms (1600 samples in, 2400 samples out) per Google's guidance.
 */
class AudioEngine {

    companion object {
        const val INPUT_SAMPLE_RATE = 16_000
        const val OUTPUT_SAMPLE_RATE = 24_000
        const val INPUT_CHUNK_SAMPLES = 1600 // 100 ms @ 16 kHz
    }

    private var recorder: AudioRecord? = null
    private var echoCanceler: AcousticEchoCanceler? = null
    private var noiseSuppressor: NoiseSuppressor? = null
    private var player: AudioTrack? = null
    @Volatile var capturing = false
        private set

    /** RMS level 0..1 for the on-screen mic meter. */
    @Volatile var lastLevel: Float = 0f
        private set

    @SuppressLint("MissingPermission")
    fun startCapture(onChunk: (ByteArray) -> Unit, onError: (String) -> Unit) {
        val minBuf = AudioRecord.getMinBufferSize(
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) {
            onError("الميكروفون مش متاح على الجهاز ده")
            return
        }
        recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            INPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf * 4
        )
        val sessionId = recorder?.audioSessionId ?: 0
        if (AcousticEchoCanceler.isAvailable()) {
            echoCanceler = AcousticEchoCanceler.create(sessionId)?.also { it.enabled = true }
        }
        if (NoiseSuppressor.isAvailable()) {
            noiseSuppressor = NoiseSuppressor.create(sessionId)?.also { it.enabled = true }
        }
        if (recorder?.state != AudioRecord.STATE_INITIALIZED) {
            onError("مقدرناش نفتح الميكروفون")
            return
        }
        recorder?.startRecording()
        capturing = true
        Thread {
            val buf = ByteArray(INPUT_CHUNK_SAMPLES * 2)
            while (capturing) {
                val read = recorder?.read(buf, 0, buf.size) ?: -1
                if (read > 0) {
                    lastLevel = rmsLevel(buf, read)
                    onChunk(buf.copyOf(read))
                } else if (read < 0) {
                    break
                }
            }
        }.apply { name = "mic-capture"; isDaemon = true }.start()
    }

    fun stopCapture() {
        capturing = false
        lastLevel = 0f
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        runCatching { echoCanceler?.release() }
        runCatching { noiseSuppressor?.release() }
        echoCanceler = null
        noiseSuppressor = null
    }

    fun startPlayback() {
        val minBuf = AudioTrack.getMinBufferSize(
            OUTPUT_SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        player = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(OUTPUT_SAMPLE_RATE)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuf * 4, 9600))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        player?.play()
        player?.setVolume(1.0f) // full volume: the other person must hear it across the room
    }

    fun playChunk(pcm24k: ByteArray) {
        player?.write(pcm24k, 0, pcm24k.size)
    }

    fun stopPlayback() {
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    private fun rmsLevel(buf: ByteArray, len: Int): Float {
        var sum = 0.0
        val samples = len / 2
        if (samples == 0) return 0f
        for (i in 0 until samples) {
            val s = ((buf[i * 2 + 1].toInt() shl 8) or (buf[i * 2].toInt() and 0xFF)).toShort().toDouble()
            sum += s * s
        }
        return (sqrt(sum / samples) / 32768.0).toFloat().coerceIn(0f, 1f)
    }
}
