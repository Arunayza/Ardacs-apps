package com.example.ardacs;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;


public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.HistoryViewHolder> {
    private List<HistoryItem> historyList;

    public HistoryAdapter(List<HistoryItem> historyList) {
        this.historyList = historyList;
    }

    @NonNull
    @Override
    public HistoryViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_history, parent, false);
        return new HistoryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HistoryViewHolder holder, int position) {
        HistoryItem item = historyList.get(position);

        // === PERBAIKAN TIMEZONE (Waktu) ===

        // 1. Tentukan Locale (Bahasa)
        Locale localeIndonesia = new Locale("id", "ID");

        // 2. Buat Formatter
        SimpleDateFormat formatter = new SimpleDateFormat("dd MMM yyyy HH:mm:ss", localeIndonesia);

        // 3. ATUR TIMEZONE (Ini perbaikannya)
        // Ambil timezone default HP (WITA/WIB/WIT) agar jamnya sesuai
        formatter.setTimeZone(TimeZone.getTimeZone("Asia/Makassar"));

        // 4. Format tanggalnya
        String tanggalJam = formatter.format(new Date(item.waktu));

        // === SELESAI PERBAIKAN ===


        // Kode pemisah (split) Anda sudah benar
        String[] parts = tanggalJam.split(" ");
        String tanggal = parts[0] + " " + parts[1] + " " + parts[2]; // dd MMM yyyy
        String jam = parts[3]; // HH:mm:ss

        holder.textJudul.setText(item.judul + " (Tikus ke-" + item.tikusKe + ")"); // Tampilkan tikus ke-
        holder.textTanggal.setText(tanggal);
        holder.textJam.setText(jam);
    }

    @Override
    public int getItemCount() {
        return historyList.size();
    }

    public static class HistoryViewHolder extends RecyclerView.ViewHolder {
        TextView textJudul, textTanggal, textJam;

        public HistoryViewHolder(@NonNull View itemView) {
            super(itemView);
            // ID View harus konsisten dengan item_history.xml

            textJudul = itemView.findViewById(R.id.textJudul);
            textTanggal = itemView.findViewById(R.id.textTanggal);
            textJam = itemView.findViewById(R.id.textJam);
        }
    }
}
