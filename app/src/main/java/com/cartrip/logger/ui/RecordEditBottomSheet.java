package com.cartrip.logger.ui;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.cartrip.logger.data.TripRepository;
import com.cartrip.logger.databinding.BottomSheetRecordBinding;
import com.cartrip.logger.model.VehicleRecord;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class RecordEditBottomSheet extends BottomSheetDialogFragment {

    private static final String ARG_TYPE   = "type";
    private static final String ARG_ID     = "id";

    private BottomSheetRecordBinding binding;
    private TripRepository repository;
    private VehicleRecord editRecord;
    private String recordType; // "fuel" or "maintenance"

    public static RecordEditBottomSheet newAddFuel() {
        Bundle args = new Bundle();
        args.putString(ARG_TYPE, "fuel");
        args.putLong(ARG_ID, -1);
        RecordEditBottomSheet f = new RecordEditBottomSheet();
        f.setArguments(args);
        return f;
    }

    public static RecordEditBottomSheet newAddMaintenance() {
        Bundle args = new Bundle();
        args.putString(ARG_TYPE, "maintenance");
        args.putLong(ARG_ID, -1);
        RecordEditBottomSheet f = new RecordEditBottomSheet();
        f.setArguments(args);
        return f;
    }

    public static RecordEditBottomSheet newEdit(VehicleRecord record) {
        Bundle args = new Bundle();
        args.putString(ARG_TYPE, record.type);
        args.putLong(ARG_ID, record.id);
        RecordEditBottomSheet f = new RecordEditBottomSheet();
        f.setArguments(args);
        return f;
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = BottomSheetRecordBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new TripRepository(requireContext());
        recordType = requireArguments().getString(ARG_TYPE, "fuel");
        long id = requireArguments().getLong(ARG_ID, -1);

        setupTabs();

        if (id > 0) {
            repository.getRecordById(id, record -> {
                editRecord = record;
                if (record != null) requireActivity().runOnUiThread(() -> populateFields(record));
            });
        } else {
            String today = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(new Date());
            binding.etDate.setText(today);
            switchTab(recordType);
        }

        binding.btnSave.setOnClickListener(v -> saveRecord());
        if (id > 0) {
            binding.btnDelete.setVisibility(View.VISIBLE);
            binding.btnDelete.setOnClickListener(v -> {
                repository.deleteRecord(id);
                dismiss();
                Toast.makeText(requireContext(), "Deleted", Toast.LENGTH_SHORT).show();
            });
        }

        // Auto-calculate total cost for fuel
        android.text.TextWatcher calc = new android.text.TextWatcher() {
            public void afterTextChanged(android.text.Editable s) { calcFuelTotal(); }
            public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            public void onTextChanged(CharSequence s, int st, int b, int c) {}
        };
        binding.etLitres.addTextChangedListener(calc);
        binding.etPricePerLitre.addTextChangedListener(calc);
    }

    private void setupTabs() {
        binding.tabFuel.setOnClickListener(v -> switchTab("fuel"));
        binding.tabMaint.setOnClickListener(v -> switchTab("maintenance"));
        switchTab(recordType);
    }

    private void switchTab(String type) {
        recordType = type;
        boolean fuel = "fuel".equals(type);
        binding.tabFuel.setSelected(fuel);
        binding.tabMaint.setSelected(!fuel);
        binding.layoutFuel.setVisibility(fuel ? View.VISIBLE : View.GONE);
        binding.layoutMaint.setVisibility(fuel ? View.GONE : View.VISIBLE);
    }

    private void populateFields(VehicleRecord r) {
        switchTab(r.type);
        binding.etDate.setText(r.date);
        binding.etOdometer.setText(String.valueOf((int) r.odometerKm));
        if ("fuel".equals(r.type)) {
            binding.etLitres.setText(String.format(Locale.getDefault(), "%.1f", r.litres));
            binding.etPricePerLitre.setText(String.format(Locale.getDefault(), "%.3f", r.pricePerLitre));
            binding.etStation.setText(r.station);
        } else {
            binding.spinnerServiceType.setText(r.serviceType, false);
            if (r.serviceCost > 0)
                binding.etServiceCost.setText(String.format(Locale.getDefault(), "%.2f", r.serviceCost));
            if (r.nextServiceKm > 0)
                binding.etNextService.setText(String.valueOf((int) r.nextServiceKm));
            binding.etMaintNotes.setText(r.notes);
        }
    }

    private void calcFuelTotal() {
        try {
            double l = Double.parseDouble(binding.etLitres.getText().toString());
            double p = Double.parseDouble(binding.etPricePerLitre.getText().toString());
            binding.tvFuelTotal.setText(String.format(Locale.getDefault(), "Total: $%.2f", l * p));
        } catch (NumberFormatException e) {
            binding.tvFuelTotal.setText("Total: —");
        }
    }

    private void saveRecord() {
        String date = binding.etDate.getText().toString().trim();
        String kmStr = binding.etOdometer.getText().toString().trim();

        if (TextUtils.isEmpty(date) || TextUtils.isEmpty(kmStr)) {
            Toast.makeText(requireContext(), "Date and KM are required", Toast.LENGTH_SHORT).show();
            return;
        }

        VehicleRecord r = (editRecord != null) ? editRecord : new VehicleRecord();
        r.type = recordType;
        r.date = date;
        r.timestamp = System.currentTimeMillis();
        try { r.odometerKm = Double.parseDouble(kmStr); } catch (NumberFormatException ignored) {}

        if ("fuel".equals(recordType)) {
            try {
                r.litres = Double.parseDouble(binding.etLitres.getText().toString());
                r.pricePerLitre = Double.parseDouble(binding.etPricePerLitre.getText().toString());
                r.totalCost = r.litres * r.pricePerLitre;
            } catch (NumberFormatException e) {
                Toast.makeText(requireContext(), "Enter litres and price", Toast.LENGTH_SHORT).show();
                return;
            }
            r.station = binding.etStation.getText().toString().trim();
        } else {
            r.serviceType = binding.spinnerServiceType.getText().toString().trim();
            if (TextUtils.isEmpty(r.serviceType)) {
                Toast.makeText(requireContext(), "Select a service type", Toast.LENGTH_SHORT).show();
                return;
            }
            try { r.serviceCost = Double.parseDouble(binding.etServiceCost.getText().toString()); } catch (NumberFormatException ignored) {}
            try { r.nextServiceKm = Double.parseDouble(binding.etNextService.getText().toString()); } catch (NumberFormatException ignored) {}
            r.notes = binding.etMaintNotes.getText().toString().trim();
        }

        if (editRecord != null) repository.updateRecord(r);
        else repository.insertRecord(r, null);

        dismiss();
        Toast.makeText(requireContext(), "Saved ✓", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
