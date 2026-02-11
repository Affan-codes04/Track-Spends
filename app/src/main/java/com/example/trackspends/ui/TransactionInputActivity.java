//package com.example.trackspends.ui;
//
//import android.annotation.SuppressLint;
//import android.content.Intent;
//import android.content.IntentFilter;
//import android.content.pm.PackageManager;
//import android.os.Bundle;
//import android.widget.Button;
//import android.widget.Spinner;
//import android.widget.TextView;
//import android.widget.Toast;
//
//import androidx.annotation.NonNull;
//import androidx.appcompat.app.AppCompatActivity;
//import androidx.core.app.ActivityCompat;
//import androidx.core.content.ContextCompat;
//import androidx.recyclerview.widget.LinearLayoutManager;
//import androidx.recyclerview.widget.RecyclerView;
//
//import com.example.trackspends.R;
//import com.example.trackspends.data.FirebaseService;
//import com.example.trackspends.model.Transaction;
//import com.example.trackspends.utils.SmsParser;
//import com.example.trackspends.utils.SmsReader;
//import com.example.trackspends.utils.SmsReceiver;
//import com.google.firebase.firestore.FirebaseFirestore;
//import com.google.firebase.firestore.QueryDocumentSnapshot;
//
//import java.text.SimpleDateFormat;
//import java.util.ArrayList;
//import java.util.Calendar;
//import java.util.List;
//import java.util.Locale;
//
//public class TransactionInputActivity extends AppCompatActivity {
//
//    private Spinner monthFilterSpinner;
//    private TextView monthSummary;
//    private RecyclerView transactionRecycler;
//
//    private Button visualizeButton, budgetButton, importSmsButton;
//
//    private FirebaseFirestore db;
//    private List<Transaction> allTransactions = new ArrayList<>();
//    private TransactionAdapter adapter;
//
//
//    @SuppressLint("MissingInflatedId")
//    @Override
//    protected void onCreate(Bundle savedInstanceState) {
//        super.onCreate(savedInstanceState);
//        setContentView(R.layout.activity_transaction_input);
//
//        // 🔹 Initialize Firebase
//        db = FirebaseFirestore.getInstance();
//
//        // 🔹 Initialize Views
//        monthFilterSpinner = findViewById(R.id.month_filter_spinner);
//        monthSummary = findViewById(R.id.month_summary);
//        transactionRecycler = findViewById(R.id.home_transaction_recycler);
//
//        visualizeButton = findViewById(R.id.visualize_button);
//        budgetButton = findViewById(R.id.budget_button);
//        importSmsButton = findViewById(R.id.import_sms);
//
//        // 🔹 RecyclerView setup
//        transactionRecycler.setLayoutManager(new LinearLayoutManager(this));
//        adapter = new TransactionAdapter(allTransactions);
//        transactionRecycler.setAdapter(adapter);
//
//        // 🔹 Permissions
////        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECEIVE_SMS)
////                == PackageManager.PERMISSION_GRANTED) {
////            registerSmsReceiver();
////        }
//
//
//        // 🔹 Load current month’s transactions
//        fetchTransactionsForCurrentMonth();
//
//        // 🗓️ Set spinner to current month by default
//        Calendar calendar = Calendar.getInstance();
//        int currentMonthIndex = calendar.get(Calendar.MONTH); // 0 = January
//        monthFilterSpinner.setSelection(currentMonthIndex);
//
//
//        // 🔹 Month filter listener
//        monthFilterSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
//            @Override
//            public void onItemSelected(android.widget.AdapterView<?> parent, android.view.View view, int position, long id) {
//                fetchTransactionsByMonth(position + 1); // month index (1 = Jan)
//            }
//
//            @Override
//            public void onNothingSelected(android.widget.AdapterView<?> parent) {}
//        });
//
//        // 🔹 Navigation Buttons
//        visualizeButton.setOnClickListener(v ->
//                startActivity(new Intent(getApplicationContext(), AnalyticsActivity.class)));
//
//        budgetButton.setOnClickListener(v ->
//                startActivity(new Intent(getApplicationContext(), BudgetActivity.class)));
//
//        importSmsButton.setOnClickListener(v -> importSmsTransactions());
//    }
//
////    private void registerSmsReceiver() {
////        if (!isReceiverRegistered) {
////            smsReceiver = new SmsReceiver();
////            IntentFilter filter = new IntentFilter("android.provider.Telephony.SMS_RECEIVED");
////            filter.setPriority(IntentFilter.SYSTEM_HIGH_PRIORITY);
////            registerReceiver(smsReceiver, filter);
////            isReceiverRegistered = true;
////            Toast.makeText(this, "📡 SMS Receiver Active", Toast.LENGTH_SHORT).show();
////        }
////    }
//
//
//
//    // 🔹 Import SMS & save to Firestore
//    private void importSmsTransactions() {
//        List<SmsParser.ParsedTransaction> smsTransactions = SmsReader.getBankSms(this);
//        FirebaseFirestore db = FirebaseFirestore.getInstance();
//
//        for (SmsParser.ParsedTransaction t : smsTransactions) {
//            db.collection("transactions").add(t);
//        }
//
//        Toast.makeText(this, "Imported " + smsTransactions.size() + " SMS transactions", Toast.LENGTH_SHORT).show();
//        fetchTransactionsForCurrentMonth(); // refresh UI
//    }
//
//    // 🔹 Fetch current month’s transactions
//    private void fetchTransactionsForCurrentMonth() {
//        Calendar calendar = Calendar.getInstance();
//        int month = calendar.get(Calendar.MONTH) + 1;
//        fetchTransactionsByMonth(month);
//    }
//
//    // 🔹 Fetch by month
//    private void fetchTransactionsByMonth(int month) {
//        db.collection("transactions")
//                .get()
//                .addOnSuccessListener(queryDocumentSnapshots -> {
//                    allTransactions.clear();
//                    double totalSpent = 0;
//
//                    for (QueryDocumentSnapshot doc : queryDocumentSnapshots) {
//                        Transaction transaction = doc.toObject(Transaction.class);
//
//                        Calendar cal = Calendar.getInstance();
//                        cal.setTime(transaction.getDate());
//                        int txnMonth = cal.get(Calendar.MONTH) + 1;
//
//                        if (txnMonth == month) {
//                            allTransactions.add(transaction);
//                            if ("sent".equalsIgnoreCase(transaction.getType()))
//                                totalSpent += transaction.getAmount();
//                        }
//                    }
//
//                    adapter.notifyDataSetChanged();
//
//                    String monthName = new SimpleDateFormat("MMMM", Locale.getDefault()).format(Calendar.getInstance().getTime());
//                    monthSummary.setText(String.format(Locale.getDefault(),
//                            "%s Spending: ₹%.2f", monthName, totalSpent));
//                })
//                .addOnFailureListener(e ->
//                        Toast.makeText(this, "Failed to fetch transactions", Toast.LENGTH_SHORT).show());
//    }
//
//    // 🔹 Handle Permission Result
////    @Override
////    protected void onDestroy() {
////        super.onDestroy();
////        if (isReceiverRegistered) {
////            unregisterReceiver(smsReceiver);
////            isReceiverRegistered = false;
////        }
////    }
//
//
//}
