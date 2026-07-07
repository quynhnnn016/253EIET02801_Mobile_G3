package com.group3.lostnfoundapplication.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.utils.CategoryUtils;

import java.util.List;

/**
 * Horizontal chip list for the Home category filter. Each chip shows an icon in a
 * circle plus a label; the selected chip gets the primary-colored circle/text.
 */
public class CategoryChipAdapter extends RecyclerView.Adapter<CategoryChipAdapter.ChipViewHolder> {

    public interface OnCategorySelectedListener {
        void onCategorySelected(String category);
    }

    private final List<String> categories;
    private final OnCategorySelectedListener listener;
    private String selectedCategory;

    public CategoryChipAdapter(List<String> categories, String initialSelection,
                                OnCategorySelectedListener listener) {
        this.categories = categories;
        this.selectedCategory = initialSelection;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ChipViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_category_chip, parent, false);
        return new ChipViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ChipViewHolder holder, int position) {
        String category = categories.get(position);
        boolean selected = category.equalsIgnoreCase(selectedCategory);

        holder.icon.setImageResource(CategoryUtils.iconFor(category));
        holder.icon.setBackgroundResource(selected
                ? R.drawable.bg_circle_chip_selected
                : R.drawable.bg_circle_chip);
        holder.icon.setImageTintList(android.content.res.ColorStateList.valueOf(
                selected ? 0xFFFFFFFF : holder.itemView.getContext().getColor(R.color.primary)));

        holder.label.setText(CategoryUtils.labelFor(holder.itemView.getContext(), category));
        holder.label.setTextColor(holder.itemView.getContext().getColor(
                selected ? R.color.primary : R.color.text_dark));

        holder.itemView.setOnClickListener(v -> {
            if (category.equalsIgnoreCase(selectedCategory)) return;
            String previous = selectedCategory;
            selectedCategory = category;
            int previousIndex = categories.indexOf(previous);
            if (previousIndex >= 0) notifyItemChanged(previousIndex);
            notifyItemChanged(holder.getBindingAdapterPosition());
            if (listener != null) listener.onCategorySelected(category);
        });
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    /** Selects the given category from an external source (e.g. the filter dialog) and re-renders. */
    public void setSelectedCategory(String category) {
        if (category.equalsIgnoreCase(selectedCategory)) return;
        String previous = selectedCategory;
        selectedCategory = category;
        int previousIndex = categories.indexOf(previous);
        if (previousIndex >= 0) notifyItemChanged(previousIndex);
        int newIndex = categories.indexOf(category);
        if (newIndex >= 0) notifyItemChanged(newIndex);
    }

    static class ChipViewHolder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView label;

        ChipViewHolder(@NonNull View itemView) {
            super(itemView);
            icon = itemView.findViewById(R.id.ivCategoryIcon);
            label = itemView.findViewById(R.id.tvCategoryLabel);
        }
    }
}
