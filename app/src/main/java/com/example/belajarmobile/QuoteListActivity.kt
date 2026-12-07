package com.example.belajarmobile

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import retrofit2.HttpException

// API pilihan sendiri (DummyJSON Quotes), pola coroutine yang sama dengan
// UserListActivity (Pertemuan 11), kini diintegrasikan dengan fitur
// Notifikasi Lokal untuk Tugas 3 Pertemuan 12.
class QuoteListActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_KUTIPAN_TEKS = "extra_kutipan_teks"
        const val EXTRA_KUTIPAN_PENULIS = "extra_kutipan_penulis"
    }

    private lateinit var tvStatusQuote: TextView
    private lateinit var btnNotifikasiKutipan: Button
    private lateinit var layoutKutipanNotif: LinearLayout
    private lateinit var tvIsiKutipanNotif: TextView
    private lateinit var tvPenulisKutipanNotif: TextView

    // Menyimpan kutipan yang menunggu persetujuan izin POST_NOTIFICATIONS
    // (null berarti pengguna menekan tombol ambil kutipan acak dari API).
    private var kutipanMenungguIzin: Quote? = null
    private var ambilAcakSetelahIzin: Boolean = false

    private val mintaIzinNotifikasi = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { diizinkan ->
        val kutipanTertunda = kutipanMenungguIzin
        val perluAmbilAcak = ambilAcakSetelahIzin
        kutipanMenungguIzin = null
        ambilAcakSetelahIzin = false

        if (diizinkan) {
            if (kutipanTertunda != null) {
                kirimKutipanKeNotifikasi(kutipanTertunda)
            } else if (perluAmbilAcak) {
                ambilDanKirimKutipanAcak()
            }
        } else {
            tvStatusQuote.text = getString(R.string.notifikasi_belum_izin)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quote_list)

        val rvQuotes = findViewById<RecyclerView>(R.id.rvQuotes)
        val progressBar = findViewById<ProgressBar>(R.id.progressBar)
        tvStatusQuote = findViewById(R.id.tvStatusQuote)
        btnNotifikasiKutipan = findViewById(R.id.btnNotifikasiKutipan)
        layoutKutipanNotif = findViewById(R.id.layoutKutipanNotif)
        tvIsiKutipanNotif = findViewById(R.id.tvIsiKutipanNotif)
        tvPenulisKutipanNotif = findViewById(R.id.tvPenulisKutipanNotif)

        rvQuotes.layoutManager = LinearLayoutManager(this)
        NotificationHelper.buatChannel(this)

        // Bila layar ini dibuka dari ketukan notifikasi, tampilkan kartu sorotannya.
        tampilkanSorotanDariIntent(intent)

        btnNotifikasiKutipan.setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationHelper.punyaIzinNotifikasi(this)
            ) {
                kutipanMenungguIzin = null
                ambilAcakSetelahIzin = true
                mintaIzinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                ambilDanKirimKutipanAcak()
            }
        }

        lifecycleScope.launch {
            try {
                progressBar.visibility = View.VISIBLE
                tvStatusQuote.text = getString(R.string.memuat_data)

                val hasil = withContext(Dispatchers.IO) {
                    RetrofitClient.quoteApi.getQuotes()
                }

                rvQuotes.adapter = QuoteAdapter(hasil.quotes) { kutipanDipilih ->
                    mintaIzinAtauKirimKutipan(kutipanDipilih)
                }
                tvStatusQuote.text = getString(R.string.kutipan_dimuat_interaktif)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val pesan = if (e is HttpException) getString(R.string.gagal_kode, e.code())
                else getString(R.string.gagal_terhubung)
                tvStatusQuote.text = pesan
                Toast.makeText(this@QuoteListActivity, pesan, Toast.LENGTH_SHORT).show()
            } finally {
                progressBar.visibility = View.GONE
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        tampilkanSorotanDariIntent(intent)
    }

    private fun tampilkanSorotanDariIntent(masukIntent: Intent?) {
        val teksKutipan = masukIntent?.getStringExtra(EXTRA_KUTIPAN_TEKS)?.trim().orEmpty()
        val penulis = masukIntent?.getStringExtra(EXTRA_KUTIPAN_PENULIS)?.trim().orEmpty()
        if (teksKutipan.isNotEmpty()) {
            tvIsiKutipanNotif.text = "\u201C$teksKutipan\u201D"
            tvPenulisKutipanNotif.text = if (penulis.isNotEmpty()) "\u2014 $penulis" else ""
            layoutKutipanNotif.visibility = View.VISIBLE
        }
    }

    private fun mintaIzinAtauKirimKutipan(quote: Quote) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.punyaIzinNotifikasi(this)
        ) {
            kutipanMenungguIzin = quote
            ambilAcakSetelahIzin = false
            mintaIzinNotifikasi.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            kirimKutipanKeNotifikasi(quote)
        }
    }

    private fun kirimKutipanKeNotifikasi(quote: Quote) {
        val terkirim = NotificationHelper.tampilkanNotifikasiKutipan(this, quote)
        if (terkirim) {
            tvStatusQuote.text = getString(
                R.string.notifikasi_kutipan_terkirim,
                quote.author,
                quote.quote
            )
            Toast.makeText(this, R.string.notifikasi_terkirim, Toast.LENGTH_SHORT).show()
        } else {
            tvStatusQuote.text = getString(R.string.notifikasi_belum_izin)
        }
    }

    private fun ambilDanKirimKutipanAcak() {
        btnNotifikasiKutipan.isEnabled = false
        tvStatusQuote.text = getString(R.string.memuat_kutipan_notifikasi)

        lifecycleScope.launch {
            try {
                val kutipanAcak = withContext(Dispatchers.IO) {
                    RetrofitClient.quoteApi.getRandomQuote()
                }
                kirimKutipanKeNotifikasi(kutipanAcak)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val pesan = if (e is HttpException) getString(R.string.gagal_kode, e.code())
                else getString(R.string.gagal_terhubung)
                tvStatusQuote.text = pesan
                Toast.makeText(this@QuoteListActivity, pesan, Toast.LENGTH_SHORT).show()
            } finally {
                btnNotifikasiKutipan.isEnabled = true
            }
        }
    }
}
