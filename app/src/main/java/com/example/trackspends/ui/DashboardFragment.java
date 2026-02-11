package com.example.trackspends.ui;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.trackspends.MainActivity;
import com.example.trackspends.R;
import com.example.trackspends.model.Transaction;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.SimpleDateFormat;
import java.util.*;

public class DashboardFragment extends Fragment {

    private TextView totalBalance, sentAmount, receivedAmount;
    private PieChart pieChart;

    // ✔ FIX 1: Define list for refresh
    private List<Transaction> transactions = new ArrayList<>();

    // ✔ FIX 2: No adapter needed (dashboard doesn’t show list)
    // private TransactionAdapter adapter;

    private FirebaseFirestore db;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);

        totalBalance = view.findViewById(R.id.total_balance_amount);
        sentAmount = view.findViewById(R.id.sent_amount);
        receivedAmount = view.findViewById(R.id.received_amount);
        pieChart = view.findViewById(R.id.dashboard_pie_chart);

        db = FirebaseFirestore.getInstance();

        ImageView syncButton = view.findViewById(R.id.sync_button);
        TextView lastSyncedText = view.findViewById(R.id.last_synced_text);


        // 🕒 Load "last synced"
        SharedPreferences prefs = requireContext().getSharedPreferences("TrackSpendsPrefs", Context.MODE_PRIVATE);
        long lastSyncMillis = prefs.getLong("last_sync_time", -1);

        if (lastSyncMillis != -1) {
            String formatted = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
                    .format(new Date(lastSyncMillis));
            lastSyncedText.setText("Last synced: " + formatted);
        } else {
            lastSyncedText.setText("Last synced: never");
        }


        // 🔁 Sync button
        syncButton.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).importSmsTransactions();
                Toast.makeText(requireContext(), "Syncing SMS...", Toast.LENGTH_SHORT).show();

                String now = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
                lastSyncedText.setText("Last synced: " + now);
            }
        });

        // First load
        loadTransactions();

        return view;
    }

    // ✔ FIX 4: Clean fetch + UI refresh
    public void loadTransactions() {
        db.collection("transactions")
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snap -> {
                    transactions.clear();
                    for (DocumentSnapshot d : snap) {
                        Transaction t = d.toObject(Transaction.class);
                        if (t != null) {
                            transactions.add(t);
                        }
                    }

                    updateDashboardCards();
                    updatePieChart();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(requireContext(), "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    // -------- Dashboard Card Update --------
    private void updateDashboardCards() {
        double total = 0, sent = 0, received = 0;

        for (Transaction t : transactions) {
            double amount = t.getAmount();
            total += amount;

            if ("sent".equalsIgnoreCase(t.getType())) {
                sent += amount;
            } else if ("received".equalsIgnoreCase(t.getType())) {
                received += amount;
            }
        }

        totalBalance.setText(String.format("₹%.2f", total));
        sentAmount.setText(String.format("₹%.2f", sent));
        receivedAmount.setText(String.format("₹%.2f", received));
    }

    // -------- Pie Chart Update --------
    private void updatePieChart() {
        Map<String, Double> categoryTotals = new HashMap<>();

        for (Transaction t : transactions) {
            if ("sent".equalsIgnoreCase(t.getType())) {
                String cat = t.getCategory() != null ? t.getCategory() : "Misc";
                categoryTotals.put(cat, categoryTotals.getOrDefault(cat, 0.0) + t.getAmount());
            }
        }

        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Double> e : categoryTotals.entrySet()) {
            entries.add(new PieEntry(e.getValue().floatValue(), e.getKey()));
        }

        if (entries.isEmpty()) {
            pieChart.clear();
            pieChart.setNoDataText("No spending data yet");
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(new int[]{
                Color.parseColor("#FF6B6B"),
                Color.parseColor("#4ECDC4"),
                Color.parseColor("#FFD166"),
                Color.parseColor("#95E1D3"),
                Color.parseColor("#C7CEEA")
        });
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);

        PieData data = new PieData(dataSet);
        pieChart.setData(data);

        pieChart.setUsePercentValues(true);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleRadius(45f);
        pieChart.setTransparentCircleRadius(50f);
        pieChart.setCenterText("Spending by Category");
        pieChart.setCenterTextSize(14f);

        Description d = new Description();
        d.setText("");
        pieChart.setDescription(d);

        pieChart.invalidate();
    }
}
