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
import com.cartrip.logger.model.TripPurpose;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class PurposeAdapter extends ListAdapter<TripPurpose, PurposeAdapter.VH> {

    private final Consumer<TripPurpose> onEdit;
    private final Consumer<TripPurpose> onDelete;

    public PurposeAdapter(Consumer<TripPurpose> onEdit, Consumer<TripPurpose> onDelete) {
        super(DIFF);
        this.onEdit = onEdit;
        this.onDelete = onDelete;
    }

    private static final DiffUtil.ItemCallback<TripPurpose> DIFF = new DiffUtil.ItemCallback<TripPurpose>() {
        @Override public boolean areItemsTheSame(@NonNull TripPurpose a, @NonNull TripPurpose b) { return a.id == b.id; }
        @Override public boolean areContentsTheSame(@NonNull TripPurpose a, @NonNull TripPurpose b) {
            return a.label.equals(b.label) && a.category.equals(b.category) && a.sortOrder == b.sortOrder;
        }
    };

    /** Called by ItemTouchHelper drag — reorders in-memory so the list looks right immediately. */
    public void moveItem(int from, int to) {
        List<TripPurpose> current = new ArrayList<>(getCurrentList());
        Collections.swap(current, from, to);
        submitList(current);
    }

    @NonNull @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_purpose, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        TripPurpose p = getItem(position);
        holder.bind(p);
        holder.itemView.setOnClickListener(v -> onEdit.accept(p));
        holder.btnDelete.setOnClickListener(v -> onDelete.accept(p));
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvLabel, tvCategory;
        View btnDelete;

        VH(@NonNull View v) {
            super(v);
            tvLabel    = v.findViewById(R.id.tv_purpose_label);
            tvCategory = v.findViewById(R.id.tv_purpose_category);
            btnDelete  = v.findViewById(R.id.btn_delete_purpose);
        }

        void bind(TripPurpose p) {
            tvLabel.setText(p.label);
            tvCategory.setText(p.category);
        }
    }
}
