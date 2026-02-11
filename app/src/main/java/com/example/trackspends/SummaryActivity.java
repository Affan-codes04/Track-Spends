package com.example.trackspends;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import android.os.Bundle;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class SummaryActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        fetchTodaySummary();
    }

    private void fetchTodaySummary() {

        FirebaseFirestore db = FirebaseFirestore.getInstance();

        Calendar start = Calendar.getInstance();
        start.set(Calendar.HOUR_OF_DAY, 0);
        start.set(Calendar.MINUTE, 0);
        start.set(Calendar.SECOND, 0);

        Calendar end = Calendar.getInstance();
        end.set(Calendar.HOUR_OF_DAY, 23);
        end.set(Calendar.MINUTE, 59);
        end.set(Calendar.SECOND, 59);

        Date startDate = start.getTime();
        Date endDate = end.getTime();

        db.collection("transactions")
                .whereGreaterThanOrEqualTo("date", startDate)
                .whereLessThanOrEqualTo("date", endDate)
                .get()
                .addOnSuccessListener(query -> {

                    double total = 0;
                    HashMap<String, Double> catMap = new HashMap<>();

                    for (QueryDocumentSnapshot doc : query) {
                        Double amt = doc.getDouble("amount");
                        if (amt != null) total += amt;

                        String cat = doc.getString("category");
                        if (cat != null)
                            catMap.put(cat, catMap.getOrDefault(cat, 0.0) + amt);
                    }

                    showDialog(total, catMap);
                });
    }


    private void showDialog(double total, Map<String, Double> map) {

        StringBuilder sb = new StringBuilder();
        sb.append("Total Spent Today: ₹").append(String.format("%.2f", total)).append("\n\n");

        for (Map.Entry<String, Double> e : map.entrySet()) {
            sb.append(e.getKey()).append(" : ₹").append(String.format("%.2f", e.getValue())).append("\n");
        }

        new AlertDialog.Builder(this)
                .setTitle("Today's Summary")
                .setMessage(sb.toString())
                .setPositiveButton("OK", (d, w) -> finish())
                .show();
    }
}
