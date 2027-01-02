package net.servisplus.arama

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telecom.Call
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.abs

/**
 * İbrahim (1.13): telefonda başka işteyken arama gelince ya da görüşme sürerken uygulamadan çıkınca
 * aramaya geri dönülemiyordu. Arama ekranı görünmediği sürece diğer uygulamaların üstünde küçük bir
 * kapsül durur: gelen aramada Cevapla/Reddet, telesekreter konuşurken Devral, konuşurken süre.
 * Dokununca arama ekranı açılır. "Diğer uygulamaların üzerinde göster" izni gerekir.
 */
object Kapsul {
    private val h = Handler(Looper.getMainLooper())
    private var app: Context? = null
    private var wm: WindowManager? = null
    private var kok: LinearLayout? = null
    private var lp: WindowManager.LayoutParams? = null
    private var mod = ""
    private var sonSekreter: Boolean? = null
    private var adYazi: TextView? = null
    private var altYazi: TextView? = null
    private var sureYazi: TextView? = null

    private val tik = object : Runnable {
        override fun run() { ciz(); if (kok != null) h.postDelayed(this, 1000) }
    }

    fun izinVar(c: Context) = Settings.canDrawOverlays(c)

    /** 1.23: gelen arama kapsülde gösterilecek mi (ekran açık, kilit yok, kapsül açık ve izinli) */
    fun gelendeGosterilir(c: Context): Boolean = try {
        val kilit = c.getSystemService(android.app.KeyguardManager::class.java)?.isKeyguardLocked == true
        val acikEkran = c.getSystemService(android.os.PowerManager::class.java)?.isInteractive == true
        Depo.kapsulAcik && Depo.gelenKapsul && izinVar(c) && acikEkran && !kilit
    } catch (_: Exception) { false }

    fun izinAyari(c: Context) {
        try {
            c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + c.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            try { c.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
        }
    }

    /** Arama ya da ekran durumu değişince çağrılır; kapsülü gösterir, değiştirir ya da kaldırır. */
    fun guncelle(c: Context) {
        app = c.applicationContext
        h.post { ciz() }
    }

    private fun ciz() {
        val c = app ?: return
        val call = Cagri.ekrandaki()
        val d = call?.let { Cagri.durum(it) }
        val goster = call != null && call !in AramaServisi.sessizde && d != Call.STATE_DISCONNECTED && !AramaEkrani.acik && Depo.kapsulAcik && izinVar(c)
        val sek = d == Call.STATE_ACTIVE && Telesekreter.durum.value != null
        if (call != null && d == Call.STATE_ACTIVE && sonSekreter != null && sonSekreter != sek) GorusmeServisi.baslat(c) // bildirimi yenile
        sonSekreter = if (call == null) null else sek
        if (!goster) { kaldir(); return }
        val yeni = when {
            d == Call.STATE_RINGING -> if (Depo.kapsulBuyuk) "gelen" else "gelenKucuk"
            sek -> "sekreter"
            d == Call.STATE_DIALING || d == Call.STATE_CONNECTING -> "aranıyor"
            else -> "konusma"
        }
        try {
            if (kok == null || yeni != mod) kur(c, yeni)
            yaz(c, call!!)
        } catch (e: Exception) {
            android.util.Log.w("Kapsul", "gösterilemedi", e); kaldir()
            // 1.23: kapsül çizilemezse gelen arama yine görünsün
            if (d == Call.STATE_RINGING && call != null) try { Bildirim.gelen(c, call) } catch (_: Exception) {}
        }
    }

    private fun kaldir() {
        h.removeCallbacks(tik)
        val k = kok ?: return
        try { wm?.removeView(k) } catch (_: Exception) {}
        kok = null; mod = ""
    }

    private fun dp(c: Context, v: Float) = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.resources.displayMetrics).toInt()

    private fun yuvarlak(renk: Int, r: Float) = GradientDrawable().apply { setColor(renk); cornerRadius = r }

    private fun metin(c: Context, s: Float, renk: Int, kalin: Boolean) = TextView(c).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, s); setTextColor(renk); maxLines = 1
        typeface = Typeface.create("sans-serif", if (kalin) Typeface.BOLD else Typeface.NORMAL)
        ellipsize = android.text.TextUtils.TruncateAt.END; includeFontPadding = false
    }

    private fun yuvarlakDugme(c: Context, boy: Int, renk: Int, ikonRenk: Int, donus: Float, tikla: () -> Unit) = FrameLayout(c).apply {
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(renk) }
        addView(ImageView(c).apply {
            setImageResource(android.R.drawable.ic_menu_call); setColorFilter(ikonRenk); rotation = donus
        }, FrameLayout.LayoutParams((boy * 0.62f).toInt(), (boy * 0.62f).toInt(), Gravity.CENTER))
        layoutParams = LinearLayout.LayoutParams(boy, boy)
        setOnClickListener { tikla() }
    }

    private fun durumCubugu(c: Context): Int {
        val id = c.resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (id > 0) c.resources.getDimensionPixelSize(id) else dp(c, 24f)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun kur(c: Context, m: String) {
        kaldir()
        val w = c.getSystemService(WindowManager::class.java); wm = w
        val buyuk = m == "gelen"
        val yuk = dp(c, if (buyuk) 72f else 40f)
        val root = LinearLayout(c).apply {
            orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
            background = yuvarlak(Color.BLACK, yuk / 2f)
            elevation = dp(c, 8f).toFloat()
            setPadding(dp(c, if (buyuk) 12f else 8f), 0, dp(c, if (buyuk) 12f else 8f), 0)
            contentDescription = "Arama kapsülü, aramaya dönmek için dokun"
        }
        adYazi = null; altYazi = null; sureYazi = null
        if (buyuk) {
            val av = metin(c, 16f, Color.WHITE, true).apply {
                gravity = Gravity.CENTER
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(0xFF8E9BB0.toInt(), 0xFF5A6478.toInt())).apply { shape = GradientDrawable.OVAL }
            }
            root.addView(av, LinearLayout.LayoutParams(dp(c, 46f), dp(c, 46f)))
            av.tag = "av"
            val kol = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(c, 12f), 0, dp(c, 8f), 0) }
            adYazi = metin(c, 16f, Color.WHITE, true); altYazi = metin(c, 12.5f, 0xFFA1A1A6.toInt(), false).apply { setPadding(0, dp(c, 4f), 0, 0) }
            kol.addView(adYazi); kol.addView(altYazi)
            root.addView(kol, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            root.addView(yuvarlakDugme(c, dp(c, 44f), 0xFFFF453A.toInt(), Color.WHITE, 135f) { Cagri.calan()?.let { Cagri.reddet(it) } }.apply { contentDescription = "Kapsülde reddet" })
            root.addView(View(c), LinearLayout.LayoutParams(dp(c, 10f), 1))
            root.addView(yuvarlakDugme(c, dp(c, 44f), 0xFF34C759.toInt(), Color.WHITE, 0f) { Cagri.calan()?.let { Cagri.cevapla(it) }; ac(c) }.apply { contentDescription = "Kapsülde cevapla" })
        } else {
            root.addView(yuvarlakDugme(c, dp(c, 24f), 0xFF34C759.toInt(), Color.BLACK, 0f) { ac(c) })
            adYazi = metin(c, 13f, Color.WHITE, true).apply { setPadding(dp(c, 9f), 0, dp(c, 8f), 0) }
            root.addView(adYazi, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { width = LinearLayout.LayoutParams.WRAP_CONTENT })
            adYazi!!.maxWidth = dp(c, 120f)
            sureYazi = metin(c, 13f, if (m == "konusma") 0xFF34C759.toInt() else 0xFFA1A1A6.toInt(), m == "konusma").apply { setPadding(0, 0, dp(c, 6f), 0) }
            root.addView(sureYazi)
            if (m == "sekreter") {
                root.addView(metin(c, 12f, Color.BLACK, true).apply {
                    text = "Devral"; gravity = Gravity.CENTER
                    background = yuvarlak(0xFF34C759.toInt(), dp(c, 13f).toFloat())
                    setPadding(dp(c, 11f), 0, dp(c, 11f), 0)
                    setOnClickListener { Telesekreter.devral(c); ac(c) }
                }, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, dp(c, 26f)))
            }
            if (m == "gelenKucuk") {
                root.addView(yuvarlakDugme(c, dp(c, 28f), 0xFFFF453A.toInt(), Color.WHITE, 135f) { Cagri.calan()?.let { Cagri.reddet(it) } }.apply { contentDescription = "Kapsülde reddet" })
                root.addView(View(c), LinearLayout.LayoutParams(dp(c, 6f), 1))
                root.addView(yuvarlakDugme(c, dp(c, 28f), 0xFF34C759.toInt(), Color.WHITE, 0f) { Cagri.calan()?.let { Cagri.cevapla(it) }; ac(c) })
            }
        }
        val p = WindowManager.LayoutParams(
            if (buyuk) c.resources.displayMetrics.widthPixels - dp(c, 24f) else WindowManager.LayoutParams.WRAP_CONTENT, yuk,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = if (buyuk) 0 else Depo.kapsulX
            y = if (buyuk) durumCubugu(c) + dp(c, 6f) else Depo.kapsulY.takeIf { it >= 0 } ?: (durumCubugu(c) + dp(c, 4f))
        }
        var basX = 0f; var basY = 0f; var lx = 0; var ly = 0; var kaydi = false
        root.setOnTouchListener { v, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { basX = e.rawX; basY = e.rawY; lx = p.x; ly = p.y; kaydi = false; true }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - basX; val dy = e.rawY - basY
                    if (!kaydi && (abs(dx) > dp(c, 8f) || abs(dy) > dp(c, 8f)) && Depo.kapsulTasi) kaydi = true
                    if (kaydi) {
                        if (!buyuk) p.x = lx + dx.toInt()
                        p.y = (ly + dy.toInt()).coerceAtLeast(0)
                        try { w.updateViewLayout(v, p) } catch (_: Exception) {}
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (kaydi) { if (!buyuk) { Depo.kapsulX = p.x; Depo.kapsulY = p.y } } else ac(c)
                    true
                }
                else -> false
            }
        }
        w.addView(root, p)
        kok = root; lp = p; mod = m
        h.removeCallbacks(tik); h.postDelayed(tik, 1000)
    }

    private fun kisaAd(s: String): String {
        val p = s.trim().split(" ").filter { it.isNotBlank() }
        return if (p.size >= 2 && p[0].firstOrNull()?.isLetter() == true) p[0] + " " + p[1].first() + "." else s
    }

    private fun sure(call: Call): String {
        val b = Cagri.baslangic[call] ?: return ""
        val s = ((System.currentTimeMillis() - b) / 1000).coerceAtLeast(0)
        return if (s >= 3600) String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) else String.format("%02d:%02d", s / 60, s % 60)
    }

    private fun yaz(c: Context, call: Call) {
        val n = Cagri.numara(call)
        val ad = if (n == null) "Gizli numara" else (Veri.adBul(c, n) ?: Numara.guzel(n))
        when (mod) {
            "gelen" -> {
                adYazi?.text = ad
                val hat = Cagri.hatSirasi(c, call).let { if (it >= 0) " · SIM ${it + 1}" else "" }
                altYazi?.text = "Gelen arama$hat"
                kok?.findViewWithTag<TextView>("av")?.text = ad.split(" ").filter { it.firstOrNull()?.isLetter() == true }.take(2).joinToString("") { it.first().uppercase() }.ifEmpty { "?" }
            }
            "gelenKucuk" -> { adYazi?.text = kisaAd(ad); sureYazi?.text = "" }
            "sekreter" -> { adYazi?.text = "Sekreter"; sureYazi?.text = sure(call) }
            "aranıyor" -> { adYazi?.text = kisaAd(ad); sureYazi?.text = "Aranıyor" }
            else -> { adYazi?.text = kisaAd(ad); sureYazi?.text = sure(call) }
        }
    }

    private fun ac(c: Context) {
        try {
            c.startActivity(Intent(c, AramaEkrani::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
        } catch (_: Exception) {}
    }
}
