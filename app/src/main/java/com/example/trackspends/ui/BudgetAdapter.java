package com.example.trackspends.ui;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackspends.R;
import com.example.trackspends.model.Budget;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

public class BudgetAdapter extends RecyclerView.Adapter<BudgetAdapter.BudgetViewHolder> {

    private final List<Budget> budgets;
    private final Context context;
    public interface BudgetClickListener {
        void onBudgetClick(Budget budget);
    }

    private BudgetClickListener listener;

    public void setListener(BudgetClickListener listener) {
        this.listener = listener;
    }

    public BudgetAdapter(List<Budget> budgets, Context context) {
        this.budgets = budgets;
        this.context = context;
    }

    @NonNull
    @Override
    public BudgetViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_budget, parent, false);
        return new BudgetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BudgetViewHolder holder, int position) {
        Budget b = budgets.get(position);

        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));
        double used = b.getUsedAmount();
        double limit = b.getLimit();
        double pct = limit > 0 ? (used / limit) * 100 : 0;
        double remaining = limit - used;

        // 🏷 Category Info
        holder.categoryName.setText(b.getCategory());
        holder.emoji.setText(getEmojiForCategory(b.getCategory()));

        // 💰 Amounts
        holder.spentAmount.setText(format.format(used));
        holder.limitAmount.setText("/ " + format.format(limit));
        holder.percentageText.setText(String.format(Locale.getDefault(), "%.0f%% used", pct));
        holder.remainingText.setText(format.format(remaining) + " remaining");

        // 📊 Progress
        holder.progressBar.setMax(100);
        holder.progressBar.setProgress((int) pct);

        // 🎨 Progress color
        if (pct >= 90)
            holder.progressBar.setProgressTintList(context.getColorStateList(R.color.red_dark));
        else if (pct >= 75)
            holder.progressBar.setProgressTintList(context.getColorStateList(R.color.yellow));
        else
            holder.progressBar.setProgressTintList(context.getColorStateList(R.color.income_color));

        // ⚠️ Alert icon
        holder.alertIcon.setVisibility(pct >= 90 ? View.VISIBLE : View.GONE);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onBudgetClick(b);
        });

    }

    @Override
    public int getItemCount() {
        return budgets.size();
    }

    private String getEmojiForCategory(String category) {
        if (category == null) return "💸";
        switch (category.toLowerCase()) {
            case "food": return "🍕";
            case "bills": return "💡";
            case "shopping": return "🛒";
            case "travel": return "🚗";
            case "subscriptions": return "🎬";
            case "pharmacy": return "🏥";
            case "education": return "📚";
            case "groceries": return "🥦";
            case "upi transfer": return "💳";
            default: return "💰";
        }
    }

    static class BudgetViewHolder extends RecyclerView.ViewHolder {
        TextView categoryName, emoji, spentAmount, limitAmount, percentageText, remainingText;
        ProgressBar progressBar;
        ImageView alertIcon;

        public BudgetViewHolder(@NonNull View itemView) {
            super(itemView);
            categoryName = itemView.findViewById(R.id.category_name);
            emoji = itemView.findViewById(R.id.category_emoji);
            spentAmount = itemView.findViewById(R.id.used_amount);
            limitAmount = itemView.findViewById(R.id.budget_limit);
            percentageText = itemView.findViewById(R.id.percentage_text);
            progressBar = itemView.findViewById(R.id.budget_progress_bar);
            alertIcon = itemView.findViewById(R.id.alert_icon);
            remainingText = itemView.findViewById(R.id.remaining_text);
        }
    }
}
