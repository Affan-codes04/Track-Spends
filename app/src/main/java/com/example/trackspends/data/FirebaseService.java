package com.example.trackspends.data;

import com.example.trackspends.model.Transaction;
import com.example.trackspends.utils.SmsParser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.FirebaseFirestore;

public class FirebaseService {

    private static final String COLLECTION_NAME = "transactions";
    private static final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private static final CollectionReference transactionsRef = db.collection(COLLECTION_NAME);

    public interface TransactionCallback {
        void onSuccess();
        void onFailure(Exception e);
    }

    public static void saveTransaction(SmsParser.ParsedTransaction parsedTransaction, TransactionCallback callback) {
        String id = transactionsRef.document().getId(); // Generate unique ID
        Transaction transaction = new Transaction(
                id,
                parsedTransaction.getAmount(),
                parsedTransaction.getName(),
                parsedTransaction.getType(),
                parsedTransaction.getCategory(),
                parsedTransaction.getDate(),
                parsedTransaction.getRaw()
        );

        transactionsRef.document(id).set(transaction)
                .addOnSuccessListener(aVoid -> callback.onSuccess())
                .addOnFailureListener(callback::onFailure);
    }
}