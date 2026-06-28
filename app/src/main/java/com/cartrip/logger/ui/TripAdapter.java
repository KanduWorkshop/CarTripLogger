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
import com.cartrip.logger.model.Trip;

import java.util.Locale;

public class TripAdapter extends ListAdapter<Trip, TripAdapter.TripViewHolder> {

    public TripAdapter() {
        super(DIFF_CALLBACK);
    }

    private static final DiffUtil.ItemCallback<Trip> DIFF_CALLBACK = new DiffUtil.ItemCallback<Trip>() {
        @Override
        public boolean areItemsTheSame(@NonNull Trip a, @NonNull Trip b) {
            return a.id == b.id;
        }

        @Override
        public boolean areContentsTheSame(@NonNull Trip a, @NonNull Trip b) {
            return a.timestamp == b.timestamp && a.startKm == b.startKm;
        }
    };

    @NonNull
    @Override
    public TripViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_trip, parent, false);
        return new TripViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull TripViewHolder holder, int position) {
        Trip trip = getItem(position);
        holder.bind(trip);
    }

    static class TripViewHolder extends RecyclerView.ViewHolder {
        TextView tvDate, tvPurpose, tvKm, tvNotes, tvSynced;

        TripViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDate = itemView.findViewById(R.id.tv_trip_date);
            tvPurpose = itemView.findViewById(R.id.tv_trip_purpose);
            tvKm = itemView.findViewById(R.id.tv_trip_km);
            tvNotes = itemView.findViewById(R.id.tv_trip_notes);
            tvSynced = itemView.findViewById(R.id.tv_trip_synced);
        }

        void bind(Trip trip) {
            tvDate.setText(trip.date + "  " + trip.time);
            tvPurpose.setText(trip.purpose);

            if (trip.getDistance() > 0) {
                tvKm.setText(String.format(Locale.getDefault(),
                        "%.0f km  (start: %.0f)", trip.getDistance(), trip.startKm));
            } else {
                tvKm.setText(String.format(Locale.getDefault(),
                        "Start: %.0f km", trip.startKm));
            }

            if (trip.notes != null && !trip.notes.isEmpty()) {
                tvNotes.setVisibility(View.VISIBLE);
                tvNotes.setText(trip.notes);
            } else {
                tvNotes.setVisibility(View.GONE);
            }

            tvSynced.setText(trip.syncedToSheets ? "☁ synced" : "local only");
        }
    }
}
