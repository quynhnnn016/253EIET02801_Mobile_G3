package com.group3.lostnfoundapplication.activities;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.RadioGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.utils.CategoryUtils;

import java.util.Arrays;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Map;

public class FilterBottomSheetFragment extends BottomSheetDialogFragment {

    public interface FilterListener {
        void onFilterApplied(Map<String, String> filters);
    }

    private FilterListener listener;
    private RadioGroup rgFilterType;
    private AutoCompleteTextView actvFilterCategory;
    private TextInputEditText etFromDate, etToDate;
    private MaterialButton btnApply;

    // Canonical backend keys (res/values/arrays.xml) kept in step with the localized
    // labels shown in the dropdown, so applying the filter sends the key, not the label.
    private String[] categoryKeys;
    private String[] categoryLabels;

    public void setFilterListener(FilterListener listener) {
        this.listener = listener;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.layout_filter_bottom_sheet, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        rgFilterType = view.findViewById(R.id.rgFilterType);
        actvFilterCategory = view.findViewById(R.id.actvFilterCategory);
        etFromDate = view.findViewById(R.id.etFilterFromDate);
        etToDate = view.findViewById(R.id.etFilterToDate);
        btnApply = view.findViewById(R.id.btnApplyFilter);

        setupCategoryDropdown();
        setupDatePickers();

        btnApply.setOnClickListener(v -> {
            Map<String, String> filters = new HashMap<>();
            
            // Post Type — backend query key is "type" (mapped to post_type server-side)
            int checkedId = rgFilterType.getCheckedRadioButtonId();
            if (checkedId == R.id.rbLost) filters.put("type", "LOST");
            else if (checkedId == R.id.rbFound) filters.put("type", "FOUND");

            // Category — map the displayed (localized) label back to its backend key
            String categoryLabel = actvFilterCategory.getText().toString();
            int labelIndex = categoryLabels != null ? Arrays.asList(categoryLabels).indexOf(categoryLabel) : -1;
            if (labelIndex > 0) { // index 0 is "all" = no filter
                filters.put("category", categoryKeys[labelIndex]);
            }

            // Date range
            String fromDate = etFromDate.getText().toString();
            if (!fromDate.isEmpty()) filters.put("fromDate", fromDate);
            
            String toDate = etToDate.getText().toString();
            if (!toDate.isEmpty()) filters.put("toDate", toDate);

            if (listener != null) {
                listener.onFilterApplied(filters);
            }
            dismiss();
        });
    }

    private void setupCategoryDropdown() {
        // Reuse the same category keys as the Home screen's chips so values always match
        // what's actually stored on posts (see res/values/arrays.xml), but display the
        // localized label the same way the chips do.
        categoryKeys = getResources().getStringArray(R.array.category_items);
        categoryLabels = new String[categoryKeys.length];
        for (int i = 0; i < categoryKeys.length; i++) {
            categoryLabels[i] = CategoryUtils.labelFor(requireContext(), categoryKeys[i]);
        }
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(), android.R.layout.simple_dropdown_item_1line, categoryLabels);
        actvFilterCategory.setAdapter(adapter);
    }

    private void setupDatePickers() {
        etFromDate.setOnClickListener(v -> showDatePicker(etFromDate));
        etToDate.setOnClickListener(v -> showDatePicker(etToDate));
    }

    private void showDatePicker(TextInputEditText editText) {
        Calendar c = Calendar.getInstance();
        new DatePickerDialog(requireContext(), (view, year, month, dayOfMonth) -> {
            String date = String.format("%04d-%02d-%02d", year, month + 1, dayOfMonth);
            editText.setText(date);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
    }
}
