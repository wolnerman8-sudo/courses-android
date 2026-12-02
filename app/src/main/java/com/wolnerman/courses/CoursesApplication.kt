package com.wolnerman.courses

import android.app.Application

class CoursesApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
    }
}
