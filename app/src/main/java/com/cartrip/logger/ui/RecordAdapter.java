package com.cartrip.logger.ui;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.cartrip.logger.R;
import com.cartrip.logger.model.VehicleRecord;

import java.util.Locale;
import java.util.function.Consumer;

public class RecordAdapter extends ListAdapter<VehicleRecord, RecordAdapter.VH> {

    private final Consumer<VehicleRecord> onEdit;
    private final Consumer<VehicleRecord> onDelete;

    public RecordAdapter(Consumer<VehicleRecord> onEdit, Consumer<VehicleRecord> onDelete) {
        super(DIFF);
        this.onEdit = onEdit;
        this.onDelete = onDelete;
    }

    private static final DiffUtil.ItemCallback<VehicleRecord> DIFF = new DiffUtil.ItemCallback<VehicleRecord>() {
        @Override public boolean areItemsTheSame(@NonNull VehicleRecord a, @NonNull VehicleRecord b) { return a.id == b.id; }
        @Override public boolean areContentsTheSame(@NonNull VehicleRecord a, @NonNull VehicleRecord b) { return a.timestamp == b.timestamp; }
    };

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_record, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        VehicleRecord r = getItem(position);
        holder.bind(r);
        holder.itemView.setOnClickListener(v -> onEdit.accept(r));
        holder.btnDelete.setOnClickListener(v -> onDelete.accept(r));
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvDate, tvType, tvMain, tvSub, tvNotes;
        View btnDelete;

        VH(@NonNull View v) {
            super(v);
            tvDate   = v.findViewById(R.id.tv_record_date);
            tvType   = v.findViewById(R.id.tv_record_type);
            tvMain   = v.findViewById(R.id.tv_record_main);
            tvSub    = v.findViewById(R.id.tv_record_sub);
            tvNotes  = v.findViewById(R.id.tv_record_notes);
            btnDelete= v.findViewById(R.id.btn_delete_record);
        }

        void bind(VehicleRecord r) {
            tvDate.setText(r.date);
            if ("fuel".equals(r.type)) {
                tvType.setText("⛽ Fuel");
                tvMain.setText(String.format(Locale.getDefault(),
                        "%.1fL @ $%.3f/L = $%.2f", r.litres, r.pricePerLitre, r.totalCost));
                tvSub.setText(String.format(Locale.getDefault(),
                        "@ %,.0f km%s", r.odometerKm,
                        r.station != null && !r.station.isEmpty() ? "  ·  " + r.station : ""));
                tvNotes.setVisibility(View.GONE);
            } else {
                tvType.setText("🔧 Maintenance");
                tvMain.setText(r.serviceType);
                String sub = String.format(Locale.getDefault(), "@ %,.0f km", r.odometerKm);
                if (r.serviceCost > 0) sub += String.format(Locale.getDefault(), "  ·  $%.2f", r.serviceCost);
                if (r.nextServiceKm > 0) sub += String.format(Locale.getDefault(), "  ·  next @ %,.0f km", r.nextServiceKm);
                tvSub.setText(sub);
                if (r.notes != null && !r.notes.isEmpty()) {
                    tvNotes.setVisibility(View.VISIBLE);
                    tvNotes.setText(r.notes);
                } else {
                    tvNotes.setVisibility(View.GONE);
                }
            }
        }
    }
}
