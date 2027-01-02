package com.wajahatnaeem.Swiftlet

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import java.nio.ByteBuffer

/** Joins a video-only MP4 and an audio-only M4A into one file (MP4, or WebM for VP9 + Opus) without re-encoding. Called from Python. */
object Muxer {
    @JvmStatic
    fun join(video: String, audio: String, out: String) {
        write(listOf(open(video, "video/"), open(audio, "audio/")), out)
    }

    /** Copies only the sound into an M4A file, or an Ogg one for Opus. Called from Python. */
    @JvmStatic
    fun extract(video: String, out: String) = write(listOf(open(video, "audio/")), out)

    private fun write(inputs: List<Pair<MediaExtractor, MediaFormat>>, out: String) {
        val muxer = MediaMuxer(
            out, if (out.endsWith(".opus")) MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG
            else if (out.endsWith(".webm")) MediaMuxer.OutputFormat.MUXER_OUTPUT_WEBM
            else MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
        )
        var finished = false
        try {
            val tracks = inputs.map { muxer.addTrack(it.second) }
            muxer.start()
            val size = inputs.maxOf {
                if (it.second.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) it.second.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE) else 0
            }
            val buffer = ByteBuffer.allocate(maxOf(size, 8 shl 20))
            val info = MediaCodec.BufferInfo()
            while (true) {
                // Always write the sample that comes first in time, so the two stay interleaved
                val i = inputs.indices.filter { inputs[it].first.sampleTrackIndex >= 0 }
                    .minByOrNull { inputs[it].first.sampleTime } ?: break
                val source = inputs[i].first
                val read = source.readSampleData(buffer, 0)
                if (read < 0) break
                val key = source.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC != 0
                info.set(0, read, source.sampleTime, if (key) MediaCodec.BUFFER_FLAG_KEY_FRAME else 0)
                muxer.writeSampleData(tracks[i], buffer, info)
                source.advance()
            }
            muxer.stop()
            finished = true
        } finally {
            muxer.release()
            inputs.forEach { it.first.release() }
            if (!finished) File(out).delete()
        }
    }

    private fun open(path: String, kind: String): Pair<MediaExtractor, MediaFormat> {
        val extractor = MediaExtractor()
        File(path).inputStream().use { extractor.setDataSource(it.fd) }
        for (i in 0 until extractor.trackCount) {
            val format = extractor.getTrackFormat(i)
            if (format.getString(MediaFormat.KEY_MIME)!!.startsWith(kind)) {
                extractor.selectTrack(i)
                return extractor to format
            }
        }
        extractor.release()
        error("No $kind track in the downloaded file")
    }
}
