//package com.example.trackspends.utils;
//
//import android.content.BroadcastReceiver;
//import android.content.Context;
//import android.content.Intent;
//import android.os.Bundle;
//import android.telephony.SmsMessage;
//import android.util.Log;
//
//import com.google.firebase.firestore.FirebaseFirestore;
//
//public class SmsReceiver extends BroadcastReceiver {
//
//    private static final String TAG = "SmsReceiver";
//
//    @Override
//    public void onReceive(Context context, Intent intent) {
//        Bundle bundle = intent.getExtras();
//        if (bundle == null) return;
//
//        Object[] pdus = (Object[]) bundle.get("pdus");
//        if (pdus == null) return;
//
//        for (Object pdu : pdus) {
//            SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu);
//            String sender = sms.getDisplayOriginatingAddress();
//            String body = sms.getMessageBody();
//
//            Log.d(TAG, "📩 New SMS received from: " + sender);
//
//            // ✅ Reuse your filtering logic here (same as SmsReader)
//            if (sender != null && sender.matches(".*(INDBNK|SBI|HDFC|ICICI|AXIS|PNB|BOB|CANARA).*")) {
//                if (body != null && body.matches("(?i).*(debited|credited|sent|received|UPI|txn|mandate).*")) {
//                    if (body.matches("(?i).*(Rs\\.?\\s?\\d+|₹\\s?\\d+).*")) {
//
//                        // Parse the SMS content using your existing parser
//                        SmsParser.ParsedTransaction parsedTransaction = SmsParser.parseSms(body);
//                        parsedTransaction.setRaw("Sender: " + sender + "\n" + body);
//
//                        // 🪄 Save directly to Firestore
//                        FirebaseFirestore.getInstance()
//                                .collection("transactions")
//                                .add(parsedTransaction)
//                                .addOnSuccessListener(doc -> Log.d(TAG, "✅ Saved new transaction: " + doc.getId()))
//                                .addOnFailureListener(e -> Log.e(TAG, "❌ Failed to save transaction", e));
//                    }
//                }
//            }
//        }
//    }
//}

package com.example.trackspends.utils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.telephony.SmsMessage;
import android.util.Log;

import com.example.trackspends.model.Budget;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

public class SmsReceiver extends BroadcastReceiver {

    private static final String TAG = "SmsReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        Bundle bundle = intent.getExtras();
        if (bundle == null) return;

        Object[] pdus = (Object[]) bundle.get("pdus");
        if (pdus == null) return;

        for (Object pdu : pdus) {
            SmsMessage sms = SmsMessage.createFromPdu((byte[]) pdu);
            String sender = sms.getDisplayOriginatingAddress();
            String body = sms.getMessageBody();

            Log.d(TAG, "📩 New SMS received from: " + sender);

            if (sender != null && sender.matches(".*(INDBNK|SBI|HDFC|ICICI|AXIS|PNB|BOB|CANARA).*")) {
                if (body != null && body.matches("(?i).*(debited|credited|sent|received|UPI|txn|mandate).*")) {
                    if (body.matches("(?i).*(Rs\\.?\\s?\\d+|₹\\s?\\d+).*")) {

                        // Parse transaction
                        SmsParser.ParsedTransaction parsedTransaction = SmsParser.parseSms(body);
                        parsedTransaction.setRaw("Sender: " + sender + "\n" + body);

                        FirebaseFirestore db = FirebaseFirestore.getInstance();

                        // Save transaction
                        db.collection("transactions")
                                .add(parsedTransaction)
                                .addOnSuccessListener(doc -> {
                                    Log.d(TAG, "✅ Saved transaction: " + doc.getId());
                                    updateBudgetForCategory(db, parsedTransaction);
                                })
                                .addOnFailureListener(e -> Log.e(TAG, "❌ Failed to save transaction", e));
                    }
                }
            }
        }
    }

    private void updateBudgetForCategory(FirebaseFirestore db, SmsParser.ParsedTransaction transaction) {
        if (transaction.getCategory() == null || transaction.getAmount() <= 0) return;

        String category = transaction.getCategory();

        db.collection("budgets")
                .document(category)
                .get()
                .addOnSuccessListener(doc -> {
                    if (doc.exists()) {
                        Double used = doc.getDouble("usedAmount");
                        if (used == null) used = 0.0;
                        double newUsed = used + transaction.getAmount();

                        doc.getReference().update("usedAmount", newUsed)
                                .addOnSuccessListener(a -> Log.d(TAG, "💰 Budget updated: +" + transaction.getAmount() + " for " + category))
                                .addOnFailureListener(e -> Log.e(TAG, "❌ Budget update failed", e));

                    } else {
                        Budget newBudget = new Budget(category, 0, transaction.getAmount());
                        db.collection("budgets").document(category)
                                .set(newBudget)
                                .addOnSuccessListener(a -> Log.d(TAG, "🆕 New budget created for " + category))
                                .addOnFailureListener(e -> Log.e(TAG, "❌ Failed to create new budget", e));
                    }
                })
                .addOnFailureListener(e -> Log.e(TAG, "❌ Failed to fetch budget", e));
    }
}
