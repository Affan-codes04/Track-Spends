package com.example.trackspends;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import com.example.trackspends.R;
import com.example.trackspends.ui.AddTransactionBottomSheet;
import com.example.trackspends.ui.AnalyticsFragment;
import com.example.trackspends.ui.BudgetFragment;
import com.example.trackspends.ui.DashboardFragment;
import com.example.trackspends.ui.TransactionsFragment;
import com.example.trackspends.utils.SmsParser;
import com.example.trackspends.utils.SmsReader;
import com.example.trackspends.utils.SmsReceiver;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import com.google.android.gms.tasks.Tasks; // add this import
import com.google.firebase.messaging.FirebaseMessaging;

import java.util.concurrent.ExecutionException; // add this import
import android.Manifest;
public class MainActivity extends AppCompatActivity {
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    // Permission granted → now schedule your notification
                    AlarmScheduler.scheduleDailyAlarm(this, 21, 30); // your time here
                } else {
                    // Permission denied
                    Toast.makeText(this, "Notification permission denied!", Toast.LENGTH_SHORT).show();
                }
            });


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        getWindow().setStatusBarColor(getResources().getColor(R.color.white)); // Set color
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR); // Dark icons

        NotificationHelper.createChannel(this);

        requestNotificationPermission();
        // Fetch FCM token on startup
        FirebaseMessaging.getInstance().getToken()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) return;

                    String token = task.getResult();

                    FirebaseFirestore.getInstance()
                            .collection("devices")
                            .document("device_affan")
                            .set(new HashMap<String, Object>() {{
                                put("token", token);
                                put("updatedAt", new java.util.Date());
                            }});

                    Log.d("FCM_TOKEN", "Token saved: " + token);
                });


        //testAlarm();


        BottomNavigationView bottomNavigation = findViewById(R.id.bottom_navigation);
        FloatingActionButton fab = findViewById(R.id.add_manual_transaction);

        fab.setOnClickListener(v -> {
            AddTransactionBottomSheet sheet = new AddTransactionBottomSheet(() -> {
                // refresh dashboard manually
                DashboardFragment f = (DashboardFragment) getSupportFragmentManager()
                        .findFragmentById(R.id.nav_host_fragment);
                if (f instanceof DashboardFragment) f.loadTransactions();
            });

            sheet.show(getSupportFragmentManager(), "AddTransactionSheet");
        });


        // Load default fragment
        loadFragment(new DashboardFragment());



        bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment selected = null;
            int id = item.getItemId();

            if (id == R.id.nav_dashboard)
                selected = new DashboardFragment();
            else if (id == R.id.nav_transactions)
                selected = new TransactionsFragment();
            else if (id == R.id.nav_budget)
                selected = new BudgetFragment();
            else if (id == R.id.nav_analytics)
                selected = new AnalyticsFragment();

            if (selected != null)
                loadFragment(selected);

            return true;
        });
    }

    @Override
    protected void onStart() {
        super.onStart();

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
                == PackageManager.PERMISSION_GRANTED) {

            importSmsTransactions();  // Auto-sync 🔥
        }
    }
    public void testAlarm() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

        Calendar c = Calendar.getInstance();
        c.add(Calendar.MINUTE, 1); // 1 minute from now

        Intent intent = new Intent(this, DailySummaryReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                999,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                c.getTimeInMillis(),
                pendingIntent
        );

        Log.d("TEST_ALARM", "Alarm set for: " + c.getTime());
        Toast.makeText(this, "⏰ Test alarm in 1 minute!", Toast.LENGTH_SHORT).show();
    }

    private boolean hasNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true; // NO permission needed for older versions
    }

//    private void requestNotificationPermission() {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
//            if (!hasNotificationPermission()) {
//                notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS);
//            } else {
//                // Already granted → schedule directly
//                AlarmScheduler.scheduleDailyAlarm(this, 15, 50);
//            }
//        } else {
//            // Older Android → no permission needed
//            AlarmScheduler.scheduleDailyAlarm(this, 15, 50);
//        }
//    }
private void requestNotificationPermission() {
    SharedPreferences prefs = getSharedPreferences("TrackSpendsPrefs", MODE_PRIVATE);
    boolean alarmSet = prefs.getBoolean("alarm_set", false);

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        if (!hasNotificationPermission()) {
            notificationPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS);
        } else {
            // permission already granted
            if (!alarmSet) {
                AlarmScheduler.scheduleDailyAlarm(this, 21, 30);
                prefs.edit().putBoolean("alarm_set", true).apply();
            }
        }
    } else {
        // old android versions
        if (!alarmSet) {
            AlarmScheduler.scheduleDailyAlarm(this, 21, 30);
            prefs.edit().putBoolean("alarm_set", true).apply();
        }
    }
}




    private static final int SMS_PERMISSION_CODE = 101;

    private void requestSmsPermission() {
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(this, android.Manifest.permission.RECEIVE_SMS)
                        != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{
                            android.Manifest.permission.READ_SMS,
                            android.Manifest.permission.RECEIVE_SMS
                    },
                    SMS_PERMISSION_CODE);
        }
    }
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == SMS_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {

                Toast.makeText(this, "SMS Permissions Granted!", Toast.LENGTH_SHORT).show();

                // User granted permission → SYNC IMMEDIATELY 🔥
                importSmsTransactions();
            }
        }
    }

    // inside MainActivity.java
    public void importSmsTransactions() {
        //getSharedPreferences("TrackSpendsPrefs", MODE_PRIVATE).edit().clear().apply();
        // Permission guard
        if (ContextCompat.checkSelfPermission(this, android.Manifest.permission.READ_SMS)
                != PackageManager.PERMISSION_GRANTED) {
            requestSmsPermission();
            Toast.makeText(this, "Please grant SMS permissions and tap Sync again.", Toast.LENGTH_LONG).show();
            return;
        }

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        SharedPreferences prefs = getSharedPreferences("TrackSpendsPrefs", MODE_PRIVATE);
        long lastSyncMillis = prefs.getLong("last_sync_time", -1);

        boolean isFirstSync = (lastSyncMillis == -1);
        long cutoffMillis;

        if (isFirstSync) {
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.set(java.util.Calendar.YEAR, 2025);
            c.set(java.util.Calendar.MONTH, java.util.Calendar.NOVEMBER);
            c.set(java.util.Calendar.DAY_OF_MONTH, 1);
            c.set(java.util.Calendar.HOUR_OF_DAY, 0);
            c.set(java.util.Calendar.MINUTE, 0);
            c.set(java.util.Calendar.SECOND, 0);
            c.set(java.util.Calendar.MILLISECOND, 0);
            cutoffMillis = c.getTimeInMillis();
        } else {
            cutoffMillis = lastSyncMillis;
        }

        Log.d("TrackSpends", "Import starting. cutoffMillis=" + cutoffMillis + " (firstSync=" + isFirstSync + ")");

        new Thread(() -> {
            List<SmsParser.ParsedTransaction> smsTransactions = SmsReader.getBankSmsSince(MainActivity.this, cutoffMillis);
            int importedCount = 0;
            long newestSmsMillis = -1L;

            com.google.firebase.firestore.WriteBatch batch = db.batch();
            com.google.firebase.firestore.CollectionReference col = db.collection("transactions");

            try {
                for (SmsParser.ParsedTransaction t : smsTransactions) {

                    // 🚫 Skip ignored messages (like mandates, OTPs, offers, failed txns)
                    if ("ignore".equalsIgnoreCase(t.getType()) ||
                            "Ignored".equalsIgnoreCase(t.getCategory())) {
                        Log.d("TrackSpends", "🧹 Skipped ignored message: " + t.getRaw());
                        continue;
                    }

                    java.util.Date smsDate = t.getDate();
                    if (smsDate == null) continue;

                    if (isFirstSync) {
                        java.util.Calendar sc = java.util.Calendar.getInstance();
                        sc.setTime(smsDate);
                        if (!(sc.get(java.util.Calendar.MONTH) == java.util.Calendar.NOVEMBER
                                && sc.get(java.util.Calendar.YEAR) == 2025)) {
                            continue;
                        }
                    }

                    String docId = t.getDate().getTime() + "_" + t.getRaw().hashCode();
                    batch.set(col.document(docId), t);
                    importedCount++;

                    long smsMillis = smsDate.getTime();
                    if (smsMillis > newestSmsMillis) newestSmsMillis = smsMillis;

                    // Commit in chunks to avoid hitting limits; use Tasks.await to block safely in background thread
                    if (importedCount % 400 == 0) {
                        // commit and wait
                        try {
                            Tasks.await(batch.commit());
                        } catch (ExecutionException ee) {
                            throw new RuntimeException("Firestore batch commit failed", ee);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException("Batch commit interrupted", ie);
                        }
                        batch = db.batch();
                    }
                }

                // commit remaining items
                try {
                    Tasks.await(batch.commit());
                } catch (ExecutionException ee) {
                    throw new RuntimeException("Firestore final batch commit failed", ee);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Final batch commit interrupted", ie);
                }

                // Only update last_sync_time if we actually imported something.
                if (importedCount > 0 && newestSmsMillis > 0) {
                    prefs.edit().putLong("last_sync_time", newestSmsMillis).apply();
                } else {
                    // nothing new imported -> don't advance last_sync_time
                }

                final int finalImported = importedCount;
                final long finalNewest = newestSmsMillis;
                runOnUiThread(() -> {
                    String formatted = new java.text.SimpleDateFormat("dd MMM yyyy, hh:mm a", java.util.Locale.getDefault())
                            .format(new java.util.Date(prefs.getLong("last_sync_time", System.currentTimeMillis())));

                    Toast.makeText(MainActivity.this,
                            "✅ Synced " + finalImported + " new SMS transactions\nLast synced: " + formatted,
                            Toast.LENGTH_LONG).show();

                    Log.d("TrackSpends", "Imported count: " + finalImported + " newestSmsMillis: " + finalNewest);
                });

            } catch (Exception e) {
                Log.e("TrackSpends", "Error during import: " + e.getMessage(), e);
                runOnUiThread(() -> {
                    Toast.makeText(MainActivity.this, "Sync failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }
    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.nav_host_fragment, fragment)
                .commit();
    }
}
