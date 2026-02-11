package com.example.trackspends.ui;

import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackspends.R;
import com.example.trackspends.model.Budget;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class BudgetActivity extends AppCompatActivity {

    private RecyclerView budgetRecyclerView;
    private BudgetAdapter budgetAdapter;
    private List<Budget> budgets;

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_budget);

        budgetRecyclerView = findViewById(R.id.budget_recycler_view);
        budgetRecyclerView.setLayoutManager(new LinearLayoutManager(this));

        budgets = new ArrayList<>();
        budgetAdapter = new BudgetAdapter(budgets, this);
        budgetRecyclerView.setAdapter(budgetAdapter);

        // 🔁 Reset budgets monthly
        checkAndResetBudgets();

        // 🔹 Fetch from Firestore
        fetchBudgets();
    }

    private void fetchBudgets() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();

        db.collection("budgets")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    budgets.clear();

                    if (queryDocumentSnapshots.isEmpty()) {
                        createDefaultBudgets(db);
                        return;
                    }

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Budget budget = doc.toObject(Budget.class);
                        budgets.add(budget);
                    }

                    budgetAdapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "❌ Failed to fetch budgets: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private void createDefaultBudgets(FirebaseFirestore db) {
        String[] categories = {"Food", "Bills", "Shopping", "Subscriptions", "Travel", "Groceries", "Pharmacy", "UPI Transfer", "Misc"};
        double[] defaultLimits = {5000, 3000, 4000, 1000, 2000, 2500, 1500, 5000, 1000};

        budgets.clear();
        for (int i = 0; i < categories.length; i++) {
            Budget budget = new Budget(categories[i], defaultLimits[i], 0);
            db.collection("budgets").document(categories[i]).set(budget);
            budgets.add(budget);
        }

        budgetAdapter.notifyDataSetChanged();
        Toast.makeText(this, "✅ Default budgets created", Toast.LENGTH_SHORT).show();
    }

    private void checkAndResetBudgets() {
        SharedPreferences prefs = getSharedPreferences("TrackSpendsPrefs", MODE_PRIVATE);
        int savedMonth = prefs.getInt("lastResetMonth", -1);
        int currentMonth = Calendar.getInstance().get(Calendar.MONTH);

        if (savedMonth != currentMonth) {
            resetMonthlyBudgets();
            prefs.edit().putInt("lastResetMonth", currentMonth).apply();
        }
    }

    private void resetMonthlyBudgets() {
        FirebaseFirestore db = FirebaseFirestore.getInstance();
        db.collection("budgets").get()
                .addOnSuccessListener(snap -> {
                    for (QueryDocumentSnapshot doc : snap) {
                        doc.getReference().update("usedAmount", 0);
                    }
                    Toast.makeText(this, "📅 Budgets reset for new month", Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> Log.e("BudgetActivity", "❌ Failed to reset budgets", e));
    }
}
