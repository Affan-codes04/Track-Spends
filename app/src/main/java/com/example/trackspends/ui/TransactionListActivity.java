package com.example.trackspends.ui;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackspends.R;
import com.example.trackspends.model.Transaction;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.*;

public class TransactionListActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private TransactionAdapter adapter;
    private Spinner monthSpinner;

    private final List<Transaction> transactionList = new ArrayList<>();
    private FirebaseFirestore db;
    private Calendar selectedMonth = Calendar.getInstance();

    @SuppressLint("MissingInflatedId")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_transaction_list);

        db = FirebaseFirestore.getInstance();

        recyclerView = findViewById(R.id.recycler_view);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        monthSpinner = findViewById(R.id.month_spinner);

        //adapter = new TransactionAdapter(transactionList);
        recyclerView.setAdapter(adapter);

        setupMonthSpinner();
    }

    private void setupMonthSpinner() {
        // Generate last 6 months list
        List<String> months = new ArrayList<>();
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("MMMM yyyy", Locale.getDefault());
        for (int i = 0; i < 6; i++) {
            months.add(sdf.format(cal.getTime()));
            cal.add(Calendar.MONTH, -1);
        }

        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, months);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        monthSpinner.setAdapter(spinnerAdapter);
        monthSpinner.setSelection(0);

        monthSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                Calendar cal = Calendar.getInstance();
                cal.add(Calendar.MONTH, -position);
                selectedMonth = cal;
                fetchTransactionsForMonth();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    private void fetchTransactionsForMonth() {
        db.collection("transactions")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    transactionList.clear();

                    Map<String, Double> categoryTotals = new HashMap<>();

                    Calendar start = (Calendar) selectedMonth.clone();
                    start.set(Calendar.DAY_OF_MONTH, 1);
                    start.set(Calendar.HOUR_OF_DAY, 0);
                    start.set(Calendar.MINUTE, 0);
                    start.set(Calendar.SECOND, 0);

                    Calendar end = (Calendar) selectedMonth.clone();
                    end.set(Calendar.DAY_OF_MONTH, end.getActualMaximum(Calendar.DAY_OF_MONTH));
                    end.set(Calendar.HOUR_OF_DAY, 23);
                    end.set(Calendar.MINUTE, 59);
                    end.set(Calendar.SECOND, 59);

                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Transaction t = doc.toObject(Transaction.class);
                        if (t.getDate() != null && t.getDate().after(start.getTime()) && t.getDate().before(end.getTime())) {
                            transactionList.add(t);

                            if ("sent".equalsIgnoreCase(t.getType())) {
                                String category = t.getCategory() != null ? t.getCategory() : "Misc";
                                double amt = t.getAmount();
                                categoryTotals.put(category, categoryTotals.getOrDefault(category, 0.0) + amt);
                            }
                        }
                    }

                    adapter.notifyDataSetChanged();
                    updateBudgets(categoryTotals);
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to fetch transactions", Toast.LENGTH_SHORT).show());
    }

    private void updateBudgets(Map<String, Double> categoryTotals) {
        for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
            String category = entry.getKey();
            double usedAmount = entry.getValue();

            db.collection("budgets")
                    .document(category)
                    .update("usedAmount", usedAmount)
                    .addOnFailureListener(e -> {
                        Map<String, Object> newBudget = new HashMap<>();
                        newBudget.put("category", category);
                        newBudget.put("limit", 0);
                        newBudget.put("usedAmount", usedAmount);
                        db.collection("budgets").document(category).set(newBudget);
                    });
        }
    }

    private void updateTransactionCategory(String transactionId, String newCategory) {
        db.collection("transactions")
                .document(transactionId)
                .update("category", newCategory)
                .addOnSuccessListener(aVoid -> fetchTransactionsForMonth())
                .addOnFailureListener(e ->
                        Toast.makeText(this, "Failed to update category", Toast.LENGTH_SHORT).show());
    }
}
