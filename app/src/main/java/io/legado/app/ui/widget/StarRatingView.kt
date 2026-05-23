package io.legado.app.ui.widget

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.annotation.ColorInt
import io.legado.app.utils.dpToPx

class StarRatingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var rating: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 5f)
            invalidate()
        }

    var starCount: Int = 5
        set(value) {
            field = value
            invalidate()
        }

    @ColorInt
    var filledColor: Int = 0xFFFFC107.toInt()
    @ColorInt
    var emptyColor: Int = 0xFFE0E0E0.toInt()

    var starSize: Float = 24f.dpToPx().toFloat()
    var starPadding: Float = 4f.dpToPx().toFloat()

    var isInteractive: Boolean = true

    private val starPathPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val tempPath = Path()

    var onRatingChanged: ((Float) -> Unit)? = null

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val totalWidth = (starSize * starCount + starPadding * (starCount - 1)).toInt()
        val totalHeight = starSize.toInt()
        setMeasuredDimension(
            resolveSize(totalWidth + paddingLeft + paddingRight, widthMeasureSpec),
            resolveSize(totalHeight + paddingTop + paddingBottom, heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val startX = paddingLeft.toFloat()
        val centerY = (paddingTop + starSize) / 2f

        for (i in 0 until starCount) {
            val cx = startX + i * (starSize + starPadding) + starSize / 2
            val fillRatio = when {
                rating >= i + 1 -> 1f
                rating > i -> rating - i
                else -> 0f
            }

            starPathPaint.color = emptyColor
            drawStar(canvas, cx, centerY, starSize / 2, starPathPaint)

            if (fillRatio > 0f) {
                canvas.save()
                canvas.clipRect(
                    cx - starSize / 2,
                    centerY - starSize / 2,
                    cx - starSize / 2 + starSize * fillRatio,
                    centerY + starSize / 2
                )
                starPathPaint.color = filledColor
                drawStar(canvas, cx, centerY, starSize / 2, starPathPaint)
                canvas.restore()
            }
        }
    }

    private fun drawStar(canvas: Canvas, cx: Float, cy: Float, radius: Float, paint: Paint) {
        tempPath.reset()
        val innerRadius = radius * 0.382f
        for (i in 0 until 5) {
            val outerAngle = Math.toRadians((i * 72 - 90).toDouble())
            val innerAngle = Math.toRadians((i * 72 + 36 - 90).toDouble())

            val outerX = cx + radius * Math.cos(outerAngle).toFloat()
            val outerY = cy + radius * Math.sin(outerAngle).toFloat()
            val innerX = cx + innerRadius * Math.cos(innerAngle).toFloat()
            val innerY = cy + innerRadius * Math.sin(innerAngle).toFloat()

            if (i == 0) tempPath.moveTo(outerX, outerY)
            else tempPath.lineTo(outerX, outerY)
            tempPath.lineTo(innerX, innerY)
        }
        tempPath.close()
        canvas.drawPath(tempPath, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isInteractive) return false
        when (event.action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                val x = event.x - paddingLeft
                val index = (x / (starSize + starPadding)).toInt()
                val offsetInStar = x - index * (starSize + starPadding)
                val newRating = if (offsetInStar < starSize / 2 && offsetInStar > 0) {
                    index + 0.5f
                } else {
                    index + 1f
                }
                rating = newRating.coerceIn(0f, starCount.toFloat())
                onRatingChanged?.invoke(rating)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}
