package com.example.ardacs;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class NotifPintuAdapter extends RecyclerView.Adapter<NotifPintuAdapter.ViewHolder> {
    private List<NotifPintuItem> list;

    public NotifPintuAdapter(List<NotifPintuItem> list) {
        this.list = list;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pintu, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        NotifPintuItem item = list.get(position);
        holder.textStatusPintu.setText("Pintu " + (item.statusPintu.equalsIgnoreCase("terbuka") ? "Terbuka" : "Tertutup"));
        holder.textJamPintu.setText(item.jam);
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textStatusPintu, textJamPintu;
        ViewHolder(View itemView) {
            super(itemView);
            textStatusPintu = itemView.findViewById(R.id.textStatusPintu);
            textJamPintu = itemView.findViewById(R.id.textJamPintu);
        }
    }
}
