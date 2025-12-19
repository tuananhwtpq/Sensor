package com.example.baseproject.temp

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.animation.DecelerateInterpolator
import android.view.animation.Interpolator
import android.widget.FrameLayout
import androidx.annotation.Size
import com.example.baseproject.R
import kotlin.math.abs

class ParallaxLayerLayout @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    FrameLayout(context, attrs) {
    private val interpolator: Interpolator = DecelerateInterpolator()
    private var offsetIncrementPx = 0
    private var baseOffsetPx = 0
    private var scaleX = 1.0f
    private var scaleY = 1.0f
    private var translationUpdater: TranslationUpdater? = null

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.ParallaxLayerLayout)
        try {
            baseOffsetPx =
                a.getDimensionPixelSize(R.styleable.ParallaxLayerLayout_parallaxOffsetBase, -1)
            if (baseOffsetPx == -1) {
                baseOffsetPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP, DEFAULT_BASE_OFFSET_DP.toFloat(),
                    getResources().getDisplayMetrics()
                ).toInt()
            }

            offsetIncrementPx =
                a.getDimensionPixelSize(R.styleable.ParallaxLayerLayout_parallaxOffsetIncrement, -1)
            if (offsetIncrementPx == -1) {
                offsetIncrementPx = TypedValue.applyDimension(
                    TypedValue.COMPLEX_UNIT_DIP,
                    DEFAULT_OFFSET_INCREMENT_DP.toFloat(), getResources().getDisplayMetrics()
                ).toInt()
            }

            scaleX = a.getFloat(R.styleable.ParallaxLayerLayout_parallaxScaleHorizontal, 1.0f)
            scaleY = a.getFloat(R.styleable.ParallaxLayerLayout_parallaxScaleVertical, 1.0f)
            require(!(scaleX > 1.0f || scaleX < 0.0f || scaleY > 1.0f || scaleY < 0.0f)) { "Parallax scale must be a value between -1.0 and 1.0" }
        } finally {
            a.recycle()
        }
    }

    //region Offset computation
    override fun onFinishInflate() {
        super.onFinishInflate()

        computeOffsets()

        if (isInEditMode()) {
            updateTranslations(floatArrayOf(1.0f, 1.0f))
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)

        computeOffsets()

        if (isInEditMode()) {
            updateTranslations(floatArrayOf(1.0f, 1.0f))
        }
    }

    private fun computeOffsets() {
        val childCount = getChildCount()
        for (i in childCount - 1 downTo 0) {
            val child = getChildAt(i)
            val lp = child.getLayoutParams() as LayoutParams
            val index: Int
            if (lp.customIndex == -1) {
                //Reversed for parallax effect
                index = childCount - 1 - i
            } else {
                index = lp.customIndex
            }
            lp.offsetPx = offsetPxForIndex(index, lp.incrementMultiplier)
        }
    }

    private fun offsetPxForIndex(index: Int, incrementMultiplier: Float): Float {
        return incrementMultiplier * baseOffsetPx + index * offsetIncrementPx
    }

    //endregion
    //region Translation
    /**
     * @param translations X and Y translation percentage, with values from -1.0 to 1.0.
     */
    fun updateTranslations(@Size(2) translations: FloatArray) {
        require(!(abs(translations[0]) > 1 || abs(translations[1]) > 1)) { "Translation values must be between 1.0 and -1.0" }

        val childCount = getChildCount()
        for (i in childCount - 1 downTo 0) {
            val child = getChildAt(i)
            val translationsPx = calculateFinalTranslationPx(child, translations)
            child.setTranslationX(translationsPx[0])
            child.setTranslationY(translationsPx[1])
        }
    }

    fun setTranslationUpdater(translationUpdater: TranslationUpdater?) {
        if (this.translationUpdater != null) {
            this.translationUpdater!!.unSubscribe()
        }
        this.translationUpdater = translationUpdater
        this.translationUpdater!!.subscribe(this)
    }

    @Size(2)
    private fun calculateFinalTranslationPx(
        child: View,
        @Size(2) translations: FloatArray
    ): FloatArray {
        val lp = child.getLayoutParams() as LayoutParams
        if (!lp.enabled) {
            return floatArrayOf(0f, 0f)
        }
        val xSign = if (translations[0] > 0) 1 else -1
        val ySign = if (translations[1] > 0) 1 else -1

        val translationX =
            xSign * lp.offsetPx * interpolator.getInterpolation(abs(translations[0])) * scaleX
        val translationY =
            ySign * lp.offsetPx * interpolator.getInterpolation(abs(translations[1])) * scaleY

        return floatArrayOf(translationX, translationY)
    }

    //endregion
    //region LayoutParams
    override fun checkLayoutParams(p: ViewGroup.LayoutParams?): Boolean {
        return p is LayoutParams
    }

    override fun generateDefaultLayoutParams(): LayoutParams {
        return LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    override fun generateLayoutParams(attrs: AttributeSet?): LayoutParams {
        return LayoutParams(getContext(), attrs)
    }

    override fun generateLayoutParams(p: ViewGroup.LayoutParams): ViewGroup.LayoutParams {
        return LayoutParams(p.width, p.height)
    }
    //endregion
    class LayoutParams : FrameLayout.LayoutParams {
        var offsetPx = 0f
        var customIndex = -1
        var incrementMultiplier = 1.0f
        var enabled = true

        constructor(c: Context, attrs: AttributeSet?) : super(c, attrs) {
            gravity = Gravity.CENTER
            val a = c.obtainStyledAttributes(attrs, R.styleable.ParallaxLayerLayout_LayoutParams)
            try {
                customIndex =
                    a.getInt(R.styleable.ParallaxLayerLayout_LayoutParams_layout_parallaxZIndex, -1)
                incrementMultiplier = a.getFloat(
                    R.styleable.ParallaxLayerLayout_LayoutParams_layout_parallaxIncrementMultiplier,
                    1.0f
                )
                enabled = a.getBoolean(
                    R.styleable.ParallaxLayerLayout_LayoutParams_layout_parallaxEnabled, true
                )
            } finally {
                a.recycle()
            }
        }

        constructor(width: Int, height: Int) : super(width, height) {
            gravity = Gravity.CENTER
        }
    }

    companion object {
        private const val DEFAULT_BASE_OFFSET_DP = 10
        private const val DEFAULT_OFFSET_INCREMENT_DP = 5
    }
}