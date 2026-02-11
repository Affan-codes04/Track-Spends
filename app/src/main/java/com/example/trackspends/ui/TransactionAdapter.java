package com.example.trackspends.ui;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackspends.R;
import com.example.trackspends.model.Transaction;

import java.text.SimpleDateFormat;
import java.util.List;
import java.util.Locale;

public class TransactionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    public interface TransactionActionListener {
        void onEdit(Transaction t);
        void onDelete(Transaction t);
    }

    private TransactionActionListener listener;

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_TRANSACTION = 1;

    private final List<Transaction> transactions;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM d, yyyy", Locale.getDefault());
    private final SimpleDateFormat timeFormat = new SimpleDateFormat("h:mm a", Locale.getDefault());

    public TransactionAdapter(List<Transaction> transactions, TransactionActionListener listener) {
        this.transactions = transactions;
        this.listener = listener;
    }


    @Override
    public int getItemViewType(int position) {
        Transaction t = transactions.get(position);
        return "header".equalsIgnoreCase(t.getType()) ? TYPE_HEADER : TYPE_TRANSACTION;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_transaction_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_transaction, parent, false);
            return new TransactionViewHolder(view);
        }
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        holder.itemView.setOnClickListener(v -> {}); // (ignore click)
        Transaction t = transactions.get(position);

        if (holder instanceof HeaderViewHolder) {
            ((HeaderViewHolder) holder).headerTitle.setText(t.getName().replace("🗓", "").trim());
            return;
        }

        TransactionViewHolder vh = (TransactionViewHolder) holder;

        vh.title.setText(t.getName() != null ? t.getName() : "Unknown");
        vh.category.setText(t.getCategory() != null ? t.getCategory() : "Misc");
        vh.date.setText(t.getDate() != null ? dateFormat.format(t.getDate()) : "-");
        vh.time.setText(t.getDate() != null ? timeFormat.format(t.getDate()) : "-");

        vh.emoji.setText(getEmojiForCategory(t.getCategory()));

        if ("income".equalsIgnoreCase(t.getType()) || "received".equalsIgnoreCase(t.getType())) {
            vh.amount.setText("+₹" + String.format(Locale.getDefault(), "%,.2f", t.getAmount()));
            vh.amount.setTextColor(Color.parseColor("#4CAF50"));
        } else {
            vh.amount.setText("-₹" + String.format(Locale.getDefault(), "%,.2f", t.getAmount()));
            vh.amount.setTextColor(Color.parseColor("#D32F2F"));
        }

        int color = Color.parseColor(getColorForCategory(t.getCategory()));
        vh.colorStrip.setBackgroundColor(color);
    }

    @Override
    public int getItemCount() {
        return transactions.size();
    }

    // 🎯 ViewHolder for Header
    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView headerTitle;
        HeaderViewHolder(View itemView) {
            super(itemView);
            headerTitle = itemView.findViewById(R.id.header_title);
        }
    }

    // 🎯 ViewHolder for Transaction Cards
    static class TransactionViewHolder extends RecyclerView.ViewHolder {
        TextView title, date, time, category, emoji, amount;
        View colorStrip;
        CardView root;

        TransactionViewHolder(@NonNull View itemView) {
            super(itemView);
            root = (CardView) itemView;
            title = itemView.findViewById(R.id.transaction_title);
            date = itemView.findViewById(R.id.transaction_date);
            time = itemView.findViewById(R.id.transaction_time);
            category = itemView.findViewById(R.id.transaction_category);
            amount = itemView.findViewById(R.id.transaction_amount);
            emoji = itemView.findViewById(R.id.emoji_text);
            colorStrip = itemView.findViewById(R.id.category_color);
        }
    }

    // 🧠 Emoji mappings
    private String getEmojiForCategory(String category) {
        if (category == null) return "💸";
        switch (category.toLowerCase()) {
            case "food": return "🍕";
            case "shopping": return "🛒";
            case "pharmacy": return "💊";
            case "bills": return "💡";
            case "subscriptions": return "📺";
            case "travel": return "✈️";
            case "groceries": return "🥦";
            case "income": return "💰";
            case "upi transfer": return "💳";
            default: return "💸";
        }
    }

    // 🎨 Color mappings
    private String getColorForCategory(String category) {
        if (category == null) return "#9E9E9E"; // gray
        switch (category.toLowerCase()) {
            case "food": return "#FF7043";
            case "shopping": return "#42A5F5";
            case "pharmacy": return "#66BB6A";
            case "bills": return "#AB47BC";
            case "subscriptions": return "#29B6F6";
            case "travel": return "#FFCA28";
            case "groceries": return "#8BC34A";
            case "income": return "#4CAF50";
            case "upi transfer": return "#26A69A";
            case "misc": return "#9E9E9E";
            default: return "#9E9E9E";
        }
    }
}
