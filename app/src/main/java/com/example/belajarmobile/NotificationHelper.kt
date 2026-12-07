package com.example.belajarmobile

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

// Helper bersama untuk notifikasi lokal (Pertemuan 12 Latihan 3 & Tugas 3).
// Memastikan pembuatan NotificationChannel, pengecekan izin Android 13+,
// serta pengiriman notifikasi kutipan API tidak terduplikasi antar-Activity.
object NotificationHelper {
    const val CHANNEL_ID = "kartu_profil_info"
    const val NOTIF_ID_LATIHAN = 1201
    const val NOTIF_ID_KUTIPAN_BASE = 1300

    fun buatChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notifikasi_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notifikasi_channel_desc)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun punyaIzinNotifikasi(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    // Latihan 3: notifikasi lokal dasar yang membuka MainActivity saat diketuk.
    fun tampilkanNotifikasiLatihan(context: Context): Boolean {
        if (!punyaIzinNotifikasi(context)) return false

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifikasi = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(context.getString(R.string.notifikasi_title))
            .setContentText(context.getString(R.string.notifikasi_text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIF_ID_LATIHAN, notifikasi)
            true
        } catch (e: SecurityException) {
            false
        }
    }

    // Tugas 3: mengintegrasikan data REST API (Quote DummyJSON) + data lokal
    // opsional (nama profil SharedPreferences) ke notifikasi lokal BigTextStyle.
    fun tampilkanNotifikasiKutipan(context: Context, quote: Quote): Boolean {
        if (!punyaIzinNotifikasi(context)) return false

        val prefs = context.getSharedPreferences(MainActivity.PREFS_PROFIL, Context.MODE_PRIVATE)
        val namaProfil = prefs.getString(MainActivity.KEY_NAMA_TERAKHIR, "")?.trim().orEmpty()

        val judul = if (namaProfil.isNotEmpty()) {
            context.getString(R.string.notifikasi_kutipan_title_profil, namaProfil, quote.author)
        } else {
            context.getString(R.string.notifikasi_kutipan_title, quote.author)
        }
        val isiLengkap = "\u201C${quote.quote}\u201D\n\u2014 ${quote.author}"

        val intent = Intent(context, QuoteListActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(QuoteListActivity.EXTRA_KUTIPAN_TEKS, quote.quote)
            putExtra(QuoteListActivity.EXTRA_KUTIPAN_PENULIS, quote.author)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            quote.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notifikasi = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(judul)
            .setContentText("\u201C${quote.quote}\u201D")
            .setStyle(NotificationCompat.BigTextStyle().bigText(isiLengkap))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        return try {
            val notifId = NOTIF_ID_KUTIPAN_BASE + (quote.id % 500)
            NotificationManagerCompat.from(context).notify(notifId, notifikasi)
            true
        } catch (e: SecurityException) {
            false
        }
    }
}
