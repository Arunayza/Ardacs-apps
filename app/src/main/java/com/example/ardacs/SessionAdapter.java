package com.example.ardacs;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.SessionViewHolder> {
    private List<SessionItem> sessionList;

    public SessionAdapter(List<SessionItem> sessionList) {
        this.sessionList = sessionList;
    }

    @Override
    public SessionViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_session, parent, false);
        return new SessionViewHolder(view);
    }

    @Override
    public void onBindViewHolder(SessionViewHolder holder, int position) {
        SessionItem session = sessionList.get(position);
        holder.textSessionTitle.setText("Riwayat Sesi " + session.sesiKe);

        // FIX: Mengubah session.riwayat menjadi session.entries
        HistoryAdapter historyAdapter = new HistoryAdapter(session.entries);
        holder.recyclerSessionHistory.setLayoutManager(new LinearLayoutManager(holder.itemView.getContext()));
        holder.recyclerSessionHistory.setAdapter(historyAdapter);
    }

    @Override
    public int getItemCount() {
        return sessionList.size();
    }

    static class SessionViewHolder extends RecyclerView.ViewHolder {
        TextView textSessionTitle;
        RecyclerView recyclerSessionHistory;

        SessionViewHolder(View itemView) {
            super(itemView);
            // Asumsi ID ini ada di layout item_session.xml
            textSessionTitle = itemView.findViewById(R.id.textSessionTitle);
            recyclerSessionHistory = itemView.findViewById(R.id.recyclerSessionHistory);
        }
    }
}
