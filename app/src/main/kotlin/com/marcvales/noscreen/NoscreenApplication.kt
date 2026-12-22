package com.marcvales.noscreen

import android.app.Application
import android.content.Context

class NoscreenApplication : Application() {
    val container by lazy { AppContainer(this) }
}

val Context.container get() = (applicationContext as NoscreenApplication).container
