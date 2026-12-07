package com.example.belajarmobile

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// Pola yang sama dengan UserAdapter, untuk API pilihan sendiri.
// Pertemuan 12 (Tugas 3): tiap baris kutipan bisa diketuk untuk dikirim
// sebagai notifikasi lokal di HP.
class QuoteAdapter(
    private val quotes: List<Quote>,
    private val onQuoteClick: ((Quote) -> Unit)? = null
) : RecyclerView.Adapter<QuoteAdapter.QuoteViewHolder>() {

    class QuoteViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val tvKutipan: TextView = itemView.findViewById(R.id.tvKutipan)
        val tvPenulis: TextView = itemView.findViewById(R.id.tvPenulis)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): QuoteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_quote, parent, false)
        return QuoteViewHolder(view)
    }

    override fun onBindViewHolder(holder: QuoteViewHolder, position: Int) {
        val q = quotes[position]
        holder.tvKutipan.text = "\u201C" + q.quote + "\u201D"
        holder.tvPenulis.text = "\u2014 " + q.author
        holder.itemView.setOnClickListener {
            onQuoteClick?.invoke(q)
        }
    }

    override fun getItemCount(): Int = quotes.size
}
