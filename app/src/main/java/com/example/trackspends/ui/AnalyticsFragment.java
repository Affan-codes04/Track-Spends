package com.example.trackspends.ui;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.trackspends.R;
import com.example.trackspends.model.Budget;
import com.example.trackspends.model.Transaction;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Description;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsFragment extends Fragment {

    private TextView spendingSummary, changePercentageText;
    private PieChart pieChart;
    private BarChart barChart;
    private ImageView trendIcon;
    private LinearLayout changePercentageLayout;

    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public AnalyticsFragment() {
        // Required empty public constructor
    }

    @Nullable
    @Override
    @SuppressLint("MissingInflatedId")
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_analytics, container, false);

        // 🎯 Initialize Views
        spendingSummary = view.findViewById(R.id.spending_summary);
        pieChart = view.findViewById(R.id.pie_chart);
        barChart = view.findViewById(R.id.bar_chart);
//        insightText = view.findViewById(R.id.insight_text);
        changePercentageText = view.findViewById(R.id.change_percentage_text);
        trendIcon = view.findViewById(R.id.trend_icon);
        changePercentageLayout = view.findViewById(R.id.change_percentage_layout);

        // 🔥 Fetch data
        fetchTransactionsAndBudgets();

        return view;
    }

    private void fetchTransactionsAndBudgets() {
        db.collection("transactions").get()
                .addOnSuccessListener(transactionSnapshots -> {
                    List<Transaction> transactions = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : transactionSnapshots) {
                        transactions.add(doc.toObject(Transaction.class));
                    }

                    db.collection("budgets").get()
                            .addOnSuccessListener(budgetSnapshots -> {
                                List<Budget> budgets = new ArrayList<>();
                                for (QueryDocumentSnapshot doc : budgetSnapshots) {
                                    budgets.add(doc.toObject(Budget.class));
                                }

                                visualizeData(transactions);
                                generateInsights(transactions, budgets);
                            })
                            .addOnFailureListener(e -> Toast.makeText(requireContext(), "❌ Failed to fetch budgets", Toast.LENGTH_SHORT).show());
                })
                .addOnFailureListener(e -> Toast.makeText(requireContext(), "❌ Failed to fetch transactions", Toast.LENGTH_SHORT).show());
    }

    private void visualizeData(List<Transaction> transactions) {
        if (transactions.isEmpty()) {
            spendingSummary.setText("No transactions available.");
            return;
        }

        Map<String, Double> categorySpending = new HashMap<>();
        double totalSpending = 0;

        for (Transaction transaction : transactions) {
            if ("sent".equalsIgnoreCase(transaction.getType())) {
                totalSpending += transaction.getAmount();
                String category = transaction.getCategory() != null ? transaction.getCategory() : "Misc";
                categorySpending.put(category, categorySpending.getOrDefault(category, 0.0) + transaction.getAmount());
            }
        }

        // 🏆 Find top category
        String topCategory = "None";
        double maxSpend = 0;
        for (Map.Entry<String, Double> entry : categorySpending.entrySet()) {
            if (entry.getValue() > maxSpend) {
                maxSpend = entry.getValue();
                topCategory = entry.getKey();
            }
        }

        // 🧾 Update spending summary
        spendingSummary.setText(String.format("You spent ₹%.2f this month — top category: %s", totalSpending, topCategory));

        // 🥧 PIE CHART SETUP
        List<PieEntry> pieEntries = new ArrayList<>();
        for (Map.Entry<String, Double> entry : categorySpending.entrySet()) {
            pieEntries.add(new PieEntry(entry.getValue().floatValue(), entry.getKey()));
        }

        PieDataSet pieDataSet = new PieDataSet(pieEntries, "Category-wise Spending");
        pieDataSet.setColors(new int[]{
                Color.parseColor("#FF6B6B"),
                Color.parseColor("#4ECDC4"),
                Color.parseColor("#FFD166"),
                Color.parseColor("#95E1D3"),
                Color.parseColor("#C7CEEA")
        });
        pieDataSet.setValueTextColor(Color.WHITE);
        pieDataSet.setValueTextSize(12f);

        PieData pieData = new PieData(pieDataSet);
        pieChart.setData(pieData);
        pieChart.setUsePercentValues(true);
        pieChart.setDrawHoleEnabled(true);
        pieChart.setHoleColor(Color.TRANSPARENT);
        pieChart.setCenterText("Spending by Category");
        pieChart.setCenterTextSize(14f);
        Description pieDesc = new Description();
        pieDesc.setText("");
        pieChart.setDescription(pieDesc);
        pieChart.invalidate();

        // 📊 BAR CHART SETUP
        List<BarEntry> barEntries = new ArrayList<>();
        for (int i = 0; i < transactions.size(); i++) {
            Transaction t = transactions.get(i);
            if ("sent".equalsIgnoreCase(t.getType())) {
                barEntries.add(new BarEntry(i, (float) t.getAmount()));
            }
        }

        BarDataSet barDataSet = new BarDataSet(barEntries, "Transaction Amounts");
        barDataSet.setColor(Color.parseColor("#4682B4"));
        barDataSet.setValueTextColor(Color.BLACK);
        barDataSet.setValueTextSize(10f);

        BarData barData = new BarData(barDataSet);
        barChart.setData(barData);
        barChart.getDescription().setEnabled(false);
        barChart.invalidate();
    }

    private void generateInsights(List<Transaction> transactions, List<Budget> budgets) {
        double totalSpentThisMonth = 0;
        double totalSpentLastMonth = 0;
        Map<String, Double> categorySpending = new HashMap<>();

        Calendar calendar = Calendar.getInstance();
        int currentMonth = calendar.get(Calendar.MONTH);
        int currentYear = calendar.get(Calendar.YEAR);

        for (Transaction transaction : transactions) {
            calendar.setTime(transaction.getDate());
            int transactionMonth = calendar.get(Calendar.MONTH);
            int transactionYear = calendar.get(Calendar.YEAR);

            if (transactionYear == currentYear && transactionMonth == currentMonth) {
                totalSpentThisMonth += transaction.getAmount();
                categorySpending.put(transaction.getCategory(),
                        categorySpending.getOrDefault(transaction.getCategory(), 0.0) + transaction.getAmount());
            } else if (transactionYear == currentYear && transactionMonth == currentMonth - 1) {
                totalSpentLastMonth += transaction.getAmount();
            }
        }

        // 📈 Monthly change percentage
        double change = totalSpentLastMonth > 0
                ? ((totalSpentThisMonth - totalSpentLastMonth) / totalSpentLastMonth) * 100
                : 0;

        changePercentageText.setText(String.format("%.0f%%", Math.abs(change)));
        if (change < 0) {
            trendIcon.setImageResource(R.drawable.ic_trending_down);
            trendIcon.setColorFilter(Color.parseColor("#00A86B"));
            changePercentageText.setTextColor(Color.parseColor("#00A86B"));
        } else {
            trendIcon.setImageResource(R.drawable.ic_trending_up);
            trendIcon.setColorFilter(Color.parseColor("#EF476F"));
            changePercentageText.setTextColor(Color.parseColor("#EF476F"));
        }

        // 💬 Insights
//        StringBuilder insights = new StringBuilder();
//        insights.append(String.format("You spent ₹%.2f this month — ", totalSpentThisMonth));
//        if (totalSpentThisMonth < totalSpentLastMonth) {
//            insights.append(String.format("₹%.2f less than last month.\n", totalSpentLastMonth - totalSpentThisMonth));
//        } else {
//            insights.append(String.format("₹%.2f more than last month.\n", totalSpentThisMonth - totalSpentLastMonth));
//        }
//
//        for (Budget budget : budgets) {
//            double spent = categorySpending.getOrDefault(budget.getCategory(), 0.0);
//            double percentageUsed = (spent / budget.getLimit()) * 100;
//            if (percentageUsed > 90) {
//                insights.append(String.format("⚠️ You're nearing your %s budget (%.0f%% used).\n", budget.getCategory(), percentageUsed));
//            }
//        }
//
//        insightText.setText(insights.toString());
    }
}
