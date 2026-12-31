package net.servisplus.arama

import android.app.Application

class Uygulama : Application() {
    override fun onCreate() {
        super.onCreate()
        Depo.kur(this)
        Bildirim.kanallar(this)
    }
}
