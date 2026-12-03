package com.example.loc

import android.app.*
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import com.google.android.gms.location.*
import java.net.HttpURLConnection
import java.net.URL

class TrackerService : Service() {
    private lateinit var fused: FusedLocationProviderClient
    private lateinit var cb: LocationCallback

    // ВСТАВЬ СЮДА СВОЮ ССЫЛКУ ИЗ FIREBASE (ту, что ты копировал с серого поля)
    // Пример: "https://loc-tracker-60d61-default-rtdb.europe-west1.firebasedatabase.app"
    private val dbUrl = "https://loc-tracker-60d61-default-rtdb.europe-west1.firebasedatabase.app" 
    
    // Твой секретный код (придумай любой, например "david-tracker-777")
    private val secret = "david-tracker-777" 
    
    // Имя устройства
    private val device = "phone1"

    override fun onCreate() {
        super.onCreate()
        fused = LocationServices.getFusedLocationProviderClient(this)
        cb = object : LocationCallback() {
            override fun onLocationResult(r: LocationResult) { r.lastLocation?.let(::push) }
        }
    }

    override fun onStartCommand(i: Intent?, f: Int, s: Int): Int {
    val notification = notif()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        startForeground(1, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
    } else {
        startForeground(1, notification)
    }
    
    val req = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 20_000L).build()
    try { fused.requestLocationUpdates(req, cb, mainLooper) } catch (_: SecurityException) { stopSelf() }
    return START_STICKY
    }

    private fun push(loc: Location) {
        Thread {
            try {
                val conn = URL("$dbUrl/devices/$secret/$device.json").openConnection() as HttpURLConnection
                conn.requestMethod = "PUT"
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                val body = """{"lat":${loc.latitude},"lng":${loc.longitude},"acc":${loc.accuracy},"ts":${System.currentTimeMillis()}}"""
                conn.outputStream.use { it.write(body.toByteArray()) }
                conn.responseCode; conn.disconnect()
            } catch (_: Exception) {}
        }.start()
    }

    private fun notif(): Notification {
        val ch = "loc"
        if (Build.VERSION.SDK_INT >= 26)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
                .createNotificationChannel(NotificationChannel(ch, "loc", NotificationManager.IMPORTANCE_LOW))
        return Notification.Builder(this, ch).setContentTitle("Loc").setSmallIcon(android.R.drawable.ic_menu_mylocation).build()
    }

    override fun onBind(i: Intent?): IBinder? = null
}
