////package com.example.trackspends.utils;
////
////import android.content.ContentResolver;
////import android.content.Context;
////import android.database.Cursor;
////import android.net.Uri;
////import android.util.Log;
////
////import com.example.trackspends.model.Transaction;
////
////import java.util.ArrayList;
////import java.util.List;
////
////public class SmsReader {
////
////    public static List<SmsParser.ParsedTransaction> getBankSms(Context context) {
////        List<SmsParser.ParsedTransaction> transactions = new ArrayList<>();
////        ContentResolver cr = context.getContentResolver();
////
////        Uri inboxUri = Uri.parse("content://sms/inbox");
////        Cursor cursor = cr.query(inboxUri, null, null, null, "date DESC"); // latest first
////
////        if (cursor != null) {
////            int bodyIndex = cursor.getColumnIndexOrThrow("body");
////            int addressIndex = cursor.getColumnIndexOrThrow("address");
////
////            while (cursor.moveToNext()) {
////                String body = cursor.getString(bodyIndex);
////                String address = cursor.getString(addressIndex);
////
////                // ✅ Step 1: Filter sender strictly
////                // Allow only known bank senders (Indian Bank, SBI, HDFC, etc.)
////                if (address != null && address.matches(".*(INDBNK|SBI|HDFC|ICICI|AXIS|PNB|BOB|CANARA).*")) {
////
////                    // ✅ Step 2: Further check if message body indicates transaction
////                    if (body.matches("(?i).*(debited|credited|sent|received|UPI|txn|mandate).*")) {
////
////                        // ✅ Step 3: Parse amount pattern — messages must contain a valid Rs or ₹ amount
////                        if (body.matches("(?i).*(Rs\\.?\\s?\\d+|₹\\s?\\d+).*")) {
////                            SmsParser.ParsedTransaction transaction = SmsParser.parseSms(body);
////                            transaction.setName(address);
////                            transactions.add(transaction);
////                        }
////                    }
////                }
////            }
////            cursor.close();
////        }
////
////        Log.d("SmsReader", "✅ Filtered & parsed " + transactions.size() + " valid transaction SMS");
////        return transactions;
////    }
////}
//
//package com.example.trackspends.utils;
//
//import android.content.ContentResolver;
//import android.content.Context;
//import android.database.Cursor;
//import android.net.Uri;
//import android.util.Log;
//
//import java.util.ArrayList;
//import java.util.List;
//
//public class SmsReader {
//
//    public static List<SmsParser.ParsedTransaction> getBankSms(Context context) {
//        List<SmsParser.ParsedTransaction> transactions = new ArrayList<>();
//        ContentResolver cr = context.getContentResolver();
//
//        Uri inboxUri = Uri.parse("content://sms/inbox");
//        Cursor cursor = cr.query(inboxUri, null, null, null, "date DESC"); // latest first
//
//        if (cursor != null) {
//            int bodyIndex = cursor.getColumnIndexOrThrow("body");
//            int addressIndex = cursor.getColumnIndexOrThrow("address");
//
//            while (cursor.moveToNext()) {
//                String body = cursor.getString(bodyIndex);
//                String address = cursor.getString(addressIndex);
//
//                // ✅ Only known bank senders
//                if (address != null && address.matches(".*(INDBNK|SBI|HDFC|ICICI|AXIS|PNB|BOB|CANARA).*")) {
//
//                    // ✅ Ensure transaction-related SMS
//                    if (body != null && body.matches("(?i).*(debited|credited|sent|received|UPI|txn|mandate).*")) {
//
//                        // ✅ Ensure it contains valid Rs/₹ amount
//                        if (body.matches("(?i).*(Rs\\.?\\s?\\d+|₹\\s?\\d+).*")) {
//                            SmsParser.ParsedTransaction transaction = SmsParser.parseSms(body);
//
//                            // 🟢 Don't overwrite parsed name here
//                            // Instead, store sender in 'raw' for debugging
//                            transaction.setRaw("Sender: " + address + "\n" + body);
//
//                            transactions.add(transaction);
//                        }
//                    }
//                }
//            }
//            cursor.close();
//        }
//
//        Log.d("SmsReader", "✅ Parsed " + transactions.size() + " valid transaction SMS");
//        return transactions;
//    }
//}

package com.example.trackspends.utils;

import android.content.ContentResolver;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.util.Log;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SmsReader {

    /**
     * Returns parsed bank SMS newer than cutoffMillis (exclusive).
     * cutoffMillis: messages with date > cutoffMillis will be returned.
     */
    public static List<SmsParser.ParsedTransaction> getBankSmsSince(Context context, long cutoffMillis) {
        List<SmsParser.ParsedTransaction> transactions = new ArrayList<>();
        ContentResolver cr = context.getContentResolver();

        Uri inboxUri = Uri.parse("content://sms/inbox");
        String selection = "date > ?";
        String[] selectionArgs = new String[]{String.valueOf(cutoffMillis)};
        Cursor cursor = null;

        try {
            cursor = cr.query(inboxUri, null, selection, selectionArgs, "date DESC");

            if (cursor != null) {
                int bodyIndex = cursor.getColumnIndex("body");
                int addressIndex = cursor.getColumnIndex("address");
                int dateIndex = cursor.getColumnIndex("date");

                SimpleDateFormat displayFormat =
                        new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());

                while (cursor.moveToNext()) {
                    String body = bodyIndex != -1 ? cursor.getString(bodyIndex) : null;
                    String address = addressIndex != -1 ? cursor.getString(addressIndex) : null;
                    long dateMillis = dateIndex != -1 ? cursor.getLong(dateIndex) : 0L;

                    if (address == null || body == null) continue;

                    // ✅ Filter: known bank senders
                    if (!address.matches(".*(INDBNK|SBI|HDFC|ICICI|AXIS|PNB|BOB|CANARA).*"))
                        continue;

                    // ✅ Filter: must mention a transaction keyword
                    if (!body.matches("(?i).*(debited|credited|sent|received|UPI|txn|mandate).*"))
                        continue;

                    // ✅ Filter: must contain an amount
                    if (!body.matches("(?i).*(Rs\\.?\\s?\\d+|₹\\s?\\d+).*"))
                        continue;

                    // ✅ Parse the SMS text into structured data
                    SmsParser.ParsedTransaction parsed = SmsParser.parseSms(body);

                    // 🕒 Always use Android’s message timestamp (accurate date + time)
                    java.util.Date smsDate = new java.util.Date(dateMillis);
                    parsed.setDate(smsDate);

                    // 🧍 Add human-readable date for UI (e.g., "12 Nov 2025")
                    parsed.setDisplayDate(displayFormat.format(smsDate));

                    // 🪶 For debugging/logging
                    parsed.setRaw("Sender: " + address + "\nDate: " + parsed.getDisplayDate() + "\n" + body);

                    transactions.add(parsed);
                }
            }

            Log.d("SmsReader", "✅ Parsed " + transactions.size() + " valid bank SMS since " + cutoffMillis);
        } catch (Exception e) {
            Log.e("SmsReader", "❌ Error reading SMS: " + e.getMessage(), e);
        } finally {
            if (cursor != null && !cursor.isClosed()) cursor.close();
        }

        return transactions;
    }
}
