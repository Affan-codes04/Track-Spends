package com.example.trackspends.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.trackspends.R;
import com.example.trackspends.model.Transaction;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.UUID;

public class AddTransactionBottomSheet extends BottomSheetDialogFragment {

    private EditText amountInput, nameInput;
    private Spinner categorySpinner, typeSpinner;
    private Button saveBtn;

    private FirebaseFirestore db = FirebaseFirestore.getInstance();

    public interface OnTransactionAdded {
        void onAdded();
    }

    private OnTransactionAdded callback;

    public AddTransactionBottomSheet(OnTransactionAdded callback) {
        this.callback = callback;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.bottom_add_transaction, container, false);

        amountInput = view.findViewById(R.id.amount_input);
        nameInput = view.findViewById(R.id.name_input);
        categorySpinner = view.findViewById(R.id.category_spinner);
        typeSpinner = view.findViewById(R.id.type_spinner);
        saveBtn = view.findViewById(R.id.save_button);

        // Category list
        List<String> categories = Arrays.asList(
                "Food", "Bills", "Shopping", "Travel",
                "Subscriptions", "Pharmacy", "UPI Transfer", "Misc"
        );

        categorySpinner.setAdapter(new ArrayAdapter<>(
                getContext(),
                android.R.layout.simple_list_item_1,
                categories
        ));

        // Type list
        typeSpinner.setAdapter(new ArrayAdapter<>(
                getContext(),
                android.R.layout.simple_list_item_1,
                Arrays.asList("sent", "received")
        ));

        saveBtn.setOnClickListener(v -> saveTransaction());

        return view;
    }

    private void saveTransaction() {
        String amountStr = amountInput.getText().toString().trim();
        if (amountStr.isEmpty()) {
            Toast.makeText(getContext(), "Amount is required!", Toast.LENGTH_SHORT).show();
            return;
        }

        double amount = Double.parseDouble(amountStr);
        String name = nameInput.getText().toString().trim();
        if (name.isEmpty()) name = "Manual Transaction";

        String category = categorySpinner.getSelectedItem().toString();
        String type = typeSpinner.getSelectedItem().toString();

        String id = UUID.randomUUID().toString();

        Transaction t = new Transaction(
                id,
                amount,
                name,
                type,
                category,
                new Date(),
                "MANUAL_ENTRY"
        );

        db.collection("transactions").document(id)
                .set(t)
                .addOnSuccessListener(a -> {
                    Toast.makeText(getContext(), "Transaction added!", Toast.LENGTH_SHORT).show();
                    dismiss();
                    if (callback != null) callback.onAdded();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(),
                                "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }
}
