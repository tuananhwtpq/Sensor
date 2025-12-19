package com.example.baseproject.temp

import android.animation.ValueAnimator
import android.animation.ValueAnimator.AnimatorUpdateListener
import android.view.animation.LinearInterpolator

class AnimatedTranslationUpdater @JvmOverloads constructor(private val maxParallax: Float = 1.0f) :
    TranslationUpdater {
    private var parallax: ParallaxLayerLayout? = null
    private var animation: ValueAnimator? = null

    override fun subscribe(parallaxLayerLayout: ParallaxLayerLayout?) {
        this.parallax = parallaxLayerLayout
        val listener: AnimatorUpdateListener = object : AnimatorUpdateListener {
            override fun onAnimationUpdate(animator: ValueAnimator) {
                parallax!!.updateTranslations(
                    floatArrayOf(
                        animator.getAnimatedValue() as Float,
                        0.0f
                    )
                )
            }
        }

        animation = ValueAnimator.ofFloat(0.0f, maxParallax, 0.0f, -maxParallax, 0.0f)
        animation!!.setDuration(1500)
        animation!!.setInterpolator(LinearInterpolator())
        animation!!.setRepeatCount(ValueAnimator.INFINITE)
        animation!!.setRepeatMode(ValueAnimator.RESTART)
        animation!!.addUpdateListener(listener)
        animation!!.start()
    }

    override fun unSubscribe() {
        if (animation != null && animation!!.isStarted()) {
            animation!!.end()
        }
    }
}