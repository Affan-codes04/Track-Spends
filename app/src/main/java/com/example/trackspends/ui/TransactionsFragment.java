package com.example.trackspends.ui;

import android.app.AlertDialog;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.trackspends.R;
import com.example.trackspends.model.Transaction;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.*;

public class TransactionsFragment extends Fragment {

    private RecyclerView recyclerView;
    private EditText searchInput;
    private MaterialCardView filterButton;

    private TransactionAdapter adapter;
    private final List<Transaction> allTransactions = new ArrayList<>();
    private final List<Transaction> displayList = new ArrayList<>();
    TransactionAdapter.TransactionActionListener actionListener;
    ItemTouchHelper itemTouchHelper;


    private FirebaseFirestore db;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_transaction, container, false);

        db = FirebaseFirestore.getInstance();

        recyclerView = view.findViewById(R.id.transaction_recycler_view);
        searchInput = view.findViewById(R.id.search_input);
        filterButton = view.findViewById(R.id.filter_button);
        actionListener =
                new TransactionAdapter.TransactionActionListener() {
                    @Override
                    public void onEdit(Transaction t) {
                        Toast.makeText(requireContext(), "Edit: " + t.getName(), Toast.LENGTH_SHORT).show();
                    }

                    @Override
                    public void onDelete(Transaction t) {
                        Toast.makeText(requireContext(), "Delete: " + t.getName(), Toast.LENGTH_SHORT).show();

                        db.collection("transactions")
                                .whereEqualTo("date", t.getDate())
                                .get()
                                .addOnSuccessListener(s -> {
                                    for (QueryDocumentSnapshot d : s) d.getReference().delete();
                                    displayList.remove(t);
                                    adapter.notifyDataSetChanged();
                                });
                    }
                };


        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TransactionAdapter(displayList, actionListener);

        recyclerView.setAdapter(adapter);

//        SwipeController swipeController = new SwipeController(requireContext(), new SwipeController.SwipeActionCallback() {
//            @Override
//            public void onEdit(int position) {
//                Transaction t = displayList.get(position);
//                showEditDialog(t, position);
//            }
//
//            @Override
//            public void onDelete(int position) {
//                Transaction t = displayList.get(position);
//                showDeleteDialog(t, position);
//
//                db.collection("transactions")
//                        .whereEqualTo("date", t.getDate())
//                        .get()
//                        .addOnSuccessListener(s -> {
//                            for (QueryDocumentSnapshot d : s) d.getReference().delete();
//                            displayList.remove(position);
//                            adapter.notifyItemRemoved(position);
//                        });
//            }
//        });
        // ... inside onCreateView method of TransactionsFragment ...

        SwipeController swipeController = new SwipeController(requireContext(), new SwipeController.SwipeActionCallback() {
            @Override
            public void onEdit(int position) {
                // IMPORTANT: Check if the item is a header before acting
                if (adapter.getItemViewType(position) == 1) { // TYPE_TRANSACTION is 1
                    Transaction t = displayList.get(position);
                    showEditDialog(t, position);
                }
            }

            @Override
            public void onDelete(int position) {
                // IMPORTANT: Check if the item is a header before acting
                if (adapter.getItemViewType(position) == 1) { // TYPE_TRANSACTION is 1
                    Transaction t = displayList.get(position);
                    // The swipe-and-tap action triggers the confirmation dialog
                    showDeleteDialog(t, position);
                }
            }
        });


        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(swipeController);
        itemTouchHelper.attachToRecyclerView(recyclerView);
        swipeController.attachHelper(itemTouchHelper);

        recyclerView.setOnTouchListener((v, event) -> swipeController.onTouchEvent(recyclerView, event));

// ... rest of the onCreateView method ...

        fetchAndGroupTransactions();
        setupSearchFilter();
        setupFilterButton();

        return view;
    }

    private void setupSearchFilter() {
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void afterTextChanged(Editable s) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterTransactions(s.toString().trim());
            }
        });
    }

    private void setupFilterButton() {
        filterButton.setOnClickListener(v ->
                Toast.makeText(requireContext(), "Filter options coming soon!", Toast.LENGTH_SHORT).show());
    }

    private void filterTransactions(String query) {
        if (query.isEmpty()) {
            adapter = new TransactionAdapter(displayList,actionListener);
            recyclerView.setAdapter(adapter);
            return;
        }

        List<Transaction> filtered = new ArrayList<>();
        for (Transaction t : displayList) {
            if (t.getName() != null && t.getName().toLowerCase().contains(query.toLowerCase()) ||
                    t.getCategory() != null && t.getCategory().toLowerCase().contains(query.toLowerCase())) {
                filtered.add(t);
            }
        }

        recyclerView.setAdapter(new TransactionAdapter(filtered,actionListener));
    }

    private void fetchAndGroupTransactions() {
        db.collection("transactions")
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    allTransactions.clear();
                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
                        Transaction t = doc.toObject(Transaction.class);
                        if (t.getDate() != null) allTransactions.add(t);
                    }

                    displayList.clear();
                    displayList.addAll(groupTransactionsByDate(allTransactions));

                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e -> Toast.makeText(requireContext(),
                        "Failed to fetch transactions: " + e.getMessage(), Toast.LENGTH_SHORT).show());
    }

    private List<Transaction> groupTransactionsByDate(List<Transaction> transactions) {
        List<Transaction> grouped = new ArrayList<>();

        Calendar today = Calendar.getInstance();
        Calendar yesterday = Calendar.getInstance();
        yesterday.add(Calendar.DATE, -1);

        boolean addedTodayHeader = false;
        boolean addedYesterdayHeader = false;
        boolean addedOlderHeader = false;

        for (Transaction t : transactions) {
            Calendar txnCal = Calendar.getInstance();
            txnCal.setTime(t.getDate());

            boolean isToday = isSameDay(txnCal, today);
            boolean isYesterday = isSameDay(txnCal, yesterday);

            // 🧩 Add headers as pseudo "transactions"
            if (isToday && !addedTodayHeader) {
                grouped.add(makeHeader("Today"));
                addedTodayHeader = true;
            } else if (isYesterday && !addedYesterdayHeader) {
                grouped.add(makeHeader("Yesterday"));
                addedYesterdayHeader = true;
            } else if (!isToday && !isYesterday && !addedOlderHeader) {
                grouped.add(makeHeader("Older"));
                addedOlderHeader = true;
            }

            grouped.add(t);
        }

        return grouped;
    }

    private Transaction makeHeader(String title) {
        Transaction header = new Transaction();
        header.setName("🗓 " + title);
        header.setCategory("HEADER");
        header.setType("header");
        header.setAmount(0);
        return header;
    }

    private boolean isSameDay(Calendar c1, Calendar c2) {
        return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
                c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR);
    }
    private void showEditDialog(Transaction t, int position) {
        View dialogView = LayoutInflater.from(requireContext())
                .inflate(R.layout.dialog_edit_transaction, null);

        EditText nameInput = dialogView.findViewById(R.id.edit_name);
        Spinner categorySpinner = dialogView.findViewById(R.id.edit_category);
        Button cancelBtn = dialogView.findViewById(R.id.btn_cancel);
        Button saveBtn = dialogView.findViewById(R.id.btn_save);

        nameInput.setText(t.getName());

        // Fill categories
        String[] categories = {"Food", "Bills", "Shopping", "Travel", "Subscriptions",
                "Pharmacy", "UPI Transfer", "Groceries", "Misc"};

        ArrayAdapter<String> adapter2 = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_spinner_dropdown_item, categories);
        categorySpinner.setAdapter(adapter2);

        // Select existing category
        int idx = Arrays.asList(categories).indexOf(t.getCategory());
        if (idx >= 0) categorySpinner.setSelection(idx);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setView(dialogView)
                .setCancelable(false)
                .create();

        cancelBtn.setOnClickListener(v -> dialog.dismiss());

        saveBtn.setOnClickListener(v -> {
            String newName = nameInput.getText().toString().trim();
            String newCategory = categorySpinner.getSelectedItem().toString();

            String oldCategory = t.getCategory();
            double amount = t.getAmount();

            // Firestore update
            db.collection("transactions")
                    .whereEqualTo("date", t.getDate())
                    .whereEqualTo("raw", t.getRaw())
                    .get()
                    .addOnSuccessListener(snap -> {
                        for (QueryDocumentSnapshot doc : snap) {

                            doc.getReference().update(
                                    "name", newName,
                                    "category", newCategory
                            );

                            // Adjust budgets only if category changed
                            if (!oldCategory.equals(newCategory)) {
                                adjustBudgetsOnEdit(oldCategory, newCategory, amount);
                            }
                        }

                        // Update local list
                        t.setName(newName);
                        t.setCategory(newCategory);
                        adapter.notifyItemChanged(position);

                        dialog.dismiss();
                    })
                    .addOnFailureListener(e ->
                            Toast.makeText(requireContext(), "Update failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        });

        dialog.show();
    }

    private void showDeleteDialog(Transaction t, int position) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Transaction?")
                .setMessage("Are you sure you want to delete this?")
                .setPositiveButton("Delete", (d, w) -> {

                    db.collection("transactions")
                            .whereEqualTo("date", t.getDate())
                            .whereEqualTo("raw", t.getRaw())
                            .get()
                            .addOnSuccessListener(snap -> {
                                for (QueryDocumentSnapshot doc : snap) {
                                    doc.getReference().delete();

                                    // Reduce budget
                                    adjustBudgetsOnDelete(t.getCategory(), t.getAmount());

                                    displayList.remove(position);
                                    adapter.notifyItemRemoved(position);
                                }
                            });

                })
                .setNegativeButton("Cancel", null)
                .show();
    }
    private void adjustBudgetsOnEdit(String oldCat, String newCat, double amount) {

        // Reduce old category
        db.collection("budgets").document(oldCat)
                .update("usedAmount", FieldValue.increment(-amount));

        // Increase new category
        db.collection("budgets").document(newCat)
                .update("usedAmount", FieldValue.increment(amount));
    }

    private void adjustBudgetsOnDelete(String category, double amount) {
        db.collection("budgets").document(category)
                .update("usedAmount", FieldValue.increment(-amount));
    }



}
