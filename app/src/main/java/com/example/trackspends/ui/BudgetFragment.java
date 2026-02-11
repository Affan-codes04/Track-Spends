package com.example.trackspends.ui;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackspends.R;
import com.example.trackspends.model.Budget;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.*;
import java.text.NumberFormat;
import java.util.*;
import java.util.Locale;

public class BudgetFragment extends Fragment {

    private RecyclerView budgetRecyclerView;
    private BudgetAdapter budgetAdapter;
    private List<Budget> budgets = new ArrayList<>();

    private TextView totalBudgetAmount, totalSpentAmount, remainingAmount, overallPercentage;
    private ProgressBar overallProgress;
    private FirebaseFirestore db = FirebaseFirestore.getInstance();

    private ListenerRegistration txnListener; // 🔥 To track realtime changes

    @Nullable
    @Override
    @SuppressLint("MissingInflatedId")
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_budget, container, false);

        // 🎨 Initialize UI
        totalBudgetAmount = view.findViewById(R.id.total_budget_amount);
        totalSpentAmount = view.findViewById(R.id.total_spent_amount);
        remainingAmount = view.findViewById(R.id.remaining_amount);
        overallPercentage = view.findViewById(R.id.overall_percentage);
        overallProgress = view.findViewById(R.id.overall_progress);
        budgetRecyclerView = view.findViewById(R.id.budget_recycler_view);

        budgetRecyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        budgetAdapter = new BudgetAdapter(budgets, requireContext());
        budgetRecyclerView.setAdapter(budgetAdapter);
        budgetAdapter.setListener(budget -> showBudgetEditDialog(budget));


        // Reset budgets monthly if needed
        checkAndResetBudgets();

        // Initial fetch of budgets
        fetchBudgets();

        // 👂 Listen for live transaction updates
        attachTransactionListener();

        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (txnListener != null) txnListener.remove(); // stop listening
    }

    // 🔹 Realtime listener for transactions
    private void attachTransactionListener() {
        txnListener = db.collection("transactions")
                .addSnapshotListener((snapshots, e) -> {
                    if (e != null) {
                        Log.e("BudgetFragment", "❌ Listen failed: ", e);
                        return;
                    }
                    if (snapshots != null) {
                        Log.d("BudgetFragment", "🔄 Transactions changed, recalculating budgets...");
                        recalculateBudgetsFromTransactions();
                    }
                });
    }

    // 🔹 Fetch budgets or create defaults if missing
    private void fetchBudgets() {
        db.collection("budgets").get().addOnSuccessListener(snap -> {
            budgets.clear();
            if (snap.isEmpty()) {
                createDefaultBudgets();
            } else {
                for (QueryDocumentSnapshot doc : snap) {
                    budgets.add(doc.toObject(Budget.class));
                }
                updateSummaryCard();
                budgetAdapter.notifyDataSetChanged();
            }
        }).addOnFailureListener(e -> {
            Toast.makeText(getContext(), "❌ Failed to fetch budgets: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        });
    }

    // 🔹 Create default budgets
    private void createDefaultBudgets() {
        String[] categories = {"Food", "Bills", "Shopping", "Travel", "Groceries", "Subscriptions", "Pharmacy", "UPI Transfer", "Misc"};
        double[] defaultLimits = {3000, 1000, 2000, 2000,1000, 1500, 1000, 1000, 2000};

        budgets.clear();
        for (int i = 0; i < categories.length; i++) {
            Budget b = new Budget(categories[i], defaultLimits[i], 0);
            db.collection("budgets").document(categories[i]).set(b);
            budgets.add(b);
        }
        updateSummaryCard();
        budgetAdapter.notifyDataSetChanged();

        Toast.makeText(getContext(), "✅ Default budgets created", Toast.LENGTH_SHORT).show();
    }

    // 🔹 Check monthly reset
    private void checkAndResetBudgets() {
        SharedPreferences prefs = requireContext().getSharedPreferences("TrackSpendsPrefs", requireContext().MODE_PRIVATE);
        int savedMonth = prefs.getInt("lastResetMonth", -1);
        int currentMonth = Calendar.getInstance().get(Calendar.MONTH);
        if (savedMonth != currentMonth) {
            resetMonthlyBudgets();
            prefs.edit().putInt("lastResetMonth", currentMonth).apply();
        }
    }

    // 🔹 Reset budgets each new month
    private void resetMonthlyBudgets() {
        db.collection("budgets").get().addOnSuccessListener(snap -> {
            for (QueryDocumentSnapshot doc : snap) {
                doc.getReference().update("usedAmount", 0);
            }
            Toast.makeText(getContext(), "📅 Budgets reset for new month", Toast.LENGTH_SHORT).show();
        }).addOnFailureListener(e -> Log.e("BudgetFragment", "❌ Failed to reset budgets", e));
    }
    private void recalculateBudgetsFromTransactions() {
        db.collection("transactions").get().addOnSuccessListener(snap -> {
            Map<String, Double> categoryTotals = new HashMap<>();

            for (QueryDocumentSnapshot doc : snap) {
                String category = doc.getString("category");
                Double amount = doc.getDouble("amount");
                String type = doc.getString("type");

                // Only consider outgoing transactions
                if (category == null || amount == null) continue;
                if ("received".equalsIgnoreCase(type) || "refund".equalsIgnoreCase(type)) continue;

                categoryTotals.put(category, categoryTotals.getOrDefault(category, 0.0) + amount);
            }

            // ⚙️ Track completion of all update tasks
            List<Task<Void>> updateTasks = new ArrayList<>();

            for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
                String cat = entry.getKey();
                double used = entry.getValue();

                Task<Void> task = db.collection("budgets").document(cat)
                        .get()
                        .continueWithTask(t -> {
                            DocumentSnapshot doc = t.getResult();
                            if (doc != null && doc.exists()) {
                                return doc.getReference().update("usedAmount", used);
                            } else {
                                Budget newB = new Budget(cat, 5000, used);
                                return db.collection("budgets").document(cat).set(newB);
                            }
                        });

                updateTasks.add(task);
            }

            // ✅ Wait for all Firestore updates to complete
            Tasks.whenAllComplete(updateTasks)
                    .addOnSuccessListener(tasks -> {
                        Log.d("BudgetFragment", "✅ All budgets updated. Refreshing UI...");
                        fetchBudgets(); // now safe to refresh
                    })
                    .addOnFailureListener(e -> Log.e("BudgetFragment", "❌ Failed to update budgets", e));

        }).addOnFailureListener(e -> Log.e("BudgetFragment", "❌ Failed to recalc budgets", e));
    }


    // 🔹 Update summary card (totals)
    private void updateSummaryCard() {
        if (budgets.isEmpty()) return;

        double totalLimit = 0, totalUsed = 0;
        for (Budget b : budgets) {
            totalLimit += b.getLimit();
            totalUsed += b.getUsedAmount();
        }

        double overallPct = totalLimit > 0 ? (totalUsed / totalLimit) * 100 : 0;
        double remaining = totalLimit - totalUsed;

        NumberFormat format = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

        totalBudgetAmount.setText(format.format(totalLimit));
        totalSpentAmount.setText(format.format(totalUsed));
        remainingAmount.setText(format.format(remaining) + " remaining");
        overallPercentage.setText(String.format(Locale.getDefault(), "%.0f%%", overallPct));
        overallProgress.setProgress((int) overallPct);
    }
    private void showBudgetEditDialog(Budget b) {

        View view = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_edit_budget, null);

        TextView categoryVal = view.findViewById(R.id.category_value);
        EditText limitInput = view.findViewById(R.id.limit_input);
        Button save = view.findViewById(R.id.save_btn);
        Button cancel = view.findViewById(R.id.cancel_btn);

        categoryVal.setText(b.getCategory());
        limitInput.setText(String.valueOf(b.getLimit()));

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(view)
                .setCancelable(true)
                .create();

        cancel.setOnClickListener(v -> dialog.dismiss());

        save.setOnClickListener(v -> {
            String newLimitStr = limitInput.getText().toString().trim();
            if (newLimitStr.isEmpty()) {
                limitInput.setError("Enter a valid limit");
                return;
            }

            double newLimit = Double.parseDouble(newLimitStr);

            db.collection("budgets")
                    .document(b.getCategory())
                    .update("limit", newLimit)
                    .addOnSuccessListener(unused -> {
                        b.setLimit(newLimit);
                        budgetAdapter.notifyDataSetChanged();
                        updateSummaryCard();
                        Toast.makeText(requireContext(), "Budget updated!", Toast.LENGTH_SHORT).show();
                        dialog.dismiss();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(requireContext(), "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                    );
        });

        dialog.show();
    }

}
