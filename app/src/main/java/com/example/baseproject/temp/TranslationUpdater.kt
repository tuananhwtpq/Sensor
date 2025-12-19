package com.example.baseproject.temp

interface TranslationUpdater {
    fun subscribe(parallaxLayerLayout: ParallaxLayerLayout?)

    fun unSubscribe()
}