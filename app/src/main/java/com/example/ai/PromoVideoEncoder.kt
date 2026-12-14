package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.view.Surface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.max
import kotlin.math.sin

object PromoVideoEncoder {

    private const val MIME_TYPE = "video/avc"
    private const val FPS = 24
    private const val DURATION_SECONDS = 4
    private const val TOTAL_FRAMES = FPS * DURATION_SECONDS
    private const val BIT_RATE = 2_500_000
    private const val I_FRAME_INTERVAL = 1

    suspend fun encodePromoVideo(
        context: Context,
        sourceBitmap: Bitmap,
        aspectRatio: VideoAspectRatio,
        plan: VideoMotionPlan
    ): File = withContext(Dispatchers.Default) {
        val width = aspectRatio.width
        val height = aspectRatio.height
        val outDir = File(context.cacheDir, "videos").apply { mkdirs() }
        val outputFile = File(outDir, "promo_${System.currentTimeMillis()}.mp4")
        if (outputFile.exists()) outputFile.delete()

        val format = MediaFormat.createVideoFormat(MIME_TYPE, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, BIT_RATE)
            setInteger(MediaFormat.KEY_FRAME_RATE, FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, I_FRAME_INTERVAL)
        }

        var encoder: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
            encoder = MediaCodec.createEncoderByType(MIME_TYPE)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val bufferInfo = MediaCodec.BufferInfo()

            for (frameIndex in 0 until TOTAL_FRAMES) {
                val progress = frameIndex.toFloat() / (TOTAL_FRAMES - 1).coerceAtLeast(1)
                val canvas = inputSurface.lockCanvas(null)
                try {
                    drawPromoFrame(canvas, width, height, sourceBitmap, plan, progress)
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }
                drainEncoder(encoder, muxer, bufferInfo, endOfStream = false, trackIndexHolder = intArrayOf(trackIndex), muxerStartedHolder = booleanArrayOf(muxerStarted)).let {
                    trackIndex = it.first
                    muxerStarted = it.second
                }
            }

            encoder.signalEndOfInputStream()
            drainEncoder(encoder, muxer, bufferInfo, endOfStream = true, trackIndexHolder = intArrayOf(trackIndex), muxerStartedHolder = booleanArrayOf(muxerStarted))
            outputFile
        } finally {
            try {
                encoder?.stop()
            } catch (_: Exception) {
            }
            try {
                encoder?.release()
            } catch (_: Exception) {
            }
            try {
                inputSurface?.release()
            } catch (_: Exception) {
            }
            if (muxerStarted) {
                try {
                    muxer?.stop()
                } catch (_: Exception) {
                }
            }
            try {
                muxer?.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        endOfStream: Boolean,
        trackIndexHolder: IntArray,
        muxerStartedHolder: BooleanArray
    ): Pair<Int, Boolean> {
        var trackIdx = trackIndexHolder[0]
        var started = muxerStartedHolder[0]
        val timeoutUs = 10_000L

        while (true) {
            val outputIndex = encoder.dequeueOutputBuffer(bufferInfo, timeoutUs)
            when {
                outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) break
                }
                outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!started) {
                        trackIdx = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        started = true
                    }
                }
                outputIndex >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(outputIndex)
                    if (encodedData != null && (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && bufferInfo.size > 0 && started) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIdx, encodedData, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(outputIndex, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        break
                    }
                }
            }
        }
        return trackIdx to started
    }

    private fun drawPromoFrame(
        canvas: Canvas,
        width: Int,
        height: Int,
        bitmap: Bitmap,
        plan: VideoMotionPlan,
        progress: Float
    ) {
        // Dark emerald backdrop
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                Color.parseColor("#042D18"),
                Color.parseColor("#087A3F"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Smooth Ken Burns transform based on Gemini's motionStyle
        val baseScale = max(width.toFloat() / bitmap.width, height.toFloat() / bitmap.height)
        val ease = (0.5f - 0.5f * kotlin.math.cos(progress * Math.PI)).toFloat()
        val scale = when (plan.motionStyle) {
            "ZOOM_OUT" -> baseScale * (1.22f - 0.16f * ease)
            else -> baseScale * (1.06f + 0.16f * ease)
        }
        val panX = when (plan.motionStyle) {
            "PAN_RIGHT" -> (ease - 0.5f) * width * 0.10f
            "PAN_LEFT" -> (0.5f - ease) * width * 0.10f
            else -> 0f
        }

        canvas.save()
        canvas.translate(width / 2f + panX, height / 2f)
        canvas.scale(scale, scale)
        canvas.drawBitmap(bitmap, -bitmap.width / 2f, -bitmap.height / 2f, Paint(Paint.FILTER_BITMAP_FLAG))
        canvas.restore()

        // Bottom gradient scrim for crisp readable overlay text
        val scrimHeight = height * 0.42f
        val scrimPaint = Paint().apply {
            shader = LinearGradient(
                0f, height - scrimHeight, 0f, height.toFloat(),
                Color.TRANSPARENT,
                Color.argb(225, 4, 34, 18),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, height - scrimHeight, width.toFloat(), height.toFloat(), scrimPaint)

        // Animated top emerald badge pill
        val badgeAlpha = (255 * ((progress * 3f).coerceIn(0f, 1f))).toInt()
        val pulse = 1f + 0.03f * sin(progress * Math.PI * 4).toFloat()
        val pad = width * 0.045f
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(badgeAlpha, 12, 166, 83)
        }
        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(badgeAlpha, 255, 255, 255)
            textSize = (minOf(width, height) * 0.038f) * pulse
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val badgeWidth = badgeTextPaint.measureText(plan.badgeText) + pad * 1.4f
        val badgeHeight = badgeTextPaint.textSize * 2.0f
        val badgeRect = RectF(pad, pad, pad + badgeWidth, pad + badgeHeight)
        canvas.drawRoundRect(badgeRect, badgeHeight / 2f, badgeHeight / 2f, badgePaint)
        canvas.drawText(
            plan.badgeText,
            pad + pad * 0.7f,
            pad + badgeHeight * 0.67f,
            badgeTextPaint
        )

        // Slide-in headline and subtitle
        val textOffsetY = (1f - (progress * 2.5f).coerceIn(0f, 1f)) * 36f
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = minOf(width, height) * 0.064f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8F5E5")
            textSize = minOf(width, height) * 0.036f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val bottomPad = height * 0.08f
        canvas.drawText(plan.subtitle.take(55), pad, height - bottomPad + textOffsetY, subPaint)
        canvas.drawText(plan.headline.take(36), pad, height - bottomPad - subPaint.textSize * 1.6f + textOffsetY, titlePaint)
    }
}
