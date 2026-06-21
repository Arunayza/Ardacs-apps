package com.example.ardacs;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class NotifAdapter extends RecyclerView.Adapter<NotifAdapter.NotifViewHolder> {
    private List<NotifItem> notifList;

    public NotifAdapter(List<NotifItem> notifList) {
        this.notifList = notifList;
    }

    @NonNull
    @Override
    public NotifViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_notif, parent, false);
        return new NotifViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NotifViewHolder holder, int position) {
        NotifItem item = notifList.get(position);
        holder.textJam.setText(item.jam != null ? item.jam : "-");
        holder.textPesan.setText(item.pesan != null ? item.pesan : "(kosong)");
    }


    @Override
    public int getItemCount() {
        return notifList.size();
    }

    public static class NotifViewHolder extends RecyclerView.ViewHolder {
        TextView textJam, textPesan;

        public NotifViewHolder(@NonNull View itemView) {
            super(itemView);
            textJam = itemView.findViewById(R.id.textJam);
            textPesan = itemView.findViewById(R.id.textPesan);
        }
    }
}
