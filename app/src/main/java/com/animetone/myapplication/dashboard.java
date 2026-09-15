package com.animetone.myapplication;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.airbnb.lottie.LottieAnimationView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Random;
import java.util.concurrent.TimeUnit;

public class dashboard extends AppCompatActivity {

    private final Handler sessionStatusHandler = new Handler();
    private Runnable sessionStatusRunnable;
    private Runnable messageFetchRunnable;
    private boolean isConnectedGlobally = false;

    private TextView activeBotsCountTextView;
    private TextView totalUsersCountTextView;
    private TextView messagesHandledCountTextView;
    private TextView badge;

    private int currentActiveBots = 137;
    private int currentTotalUsers = 5400;
    private int currentMessagesHandled = 51600;

    private final Random random = new Random();
    private static final long ANIMATION_DURATION = 1500;
    private Switch monitorSwitch, botSwitch;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);
        setupSystemBars();

        String tempSessionId = getIntent().getStringExtra("sessionId");
        if (tempSessionId == null) {
            SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
            tempSessionId = sharedPreferences.getString("sessionId", null);
        }
        final String sessionId = tempSessionId;

        LinearLayout botToggleLayout = findViewById(R.id.botToggleLayout);
        ImageView botToggleIcon = findViewById(R.id.botToggleIcon);
        TextView botToggleText = findViewById(R.id.botToggleText);
        ImageView logoutButton = findViewById(R.id.logoutButton);
        ProgressBar logoutSpinner = findViewById(R.id.logoutSpinner);
        activeBotsCountTextView = findViewById(R.id.textViewActiveBotsCount);
        totalUsersCountTextView = findViewById(R.id.textViewTotalUsersCount);
        messagesHandledCountTextView = findViewById(R.id.textViewMessagesHandledCount);
        badge = findViewById(R.id.notificationBadge);
        ImageView bellbutton = findViewById(R.id.notificationBell);
        monitorSwitch = findViewById(R.id.switch_notify);
        botSwitch = findViewById(R.id.switch_activity);

        startContinuousAnimations();

        botToggleLayout.setOnClickListener(v -> {
            String currentText = botToggleText.getText().toString();
            if (currentText.equalsIgnoreCase("Pause bot")) {
                toggleBotStatus(sessionId, false, botToggleText, botToggleIcon);
            } else {
                toggleBotStatus(sessionId, true, botToggleText, botToggleIcon);
            }
        });

        logoutButton.setOnClickListener(v -> {
            if (isConnectedGlobally) {
                logoutButton.setEnabled(false);
                logoutButton.setVisibility(View.INVISIBLE);
                logoutSpinner.setVisibility(View.VISIBLE);
                disconnectSessionAndLogout(sessionId, logoutButton, logoutSpinner);
            } else {
                Intent intent = new Intent(dashboard.this, MainActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                finish();
            }
        });

        sessionStatusRunnable = new Runnable() {
            @Override
            public void run() {
                checkSessionAndUpdateStatus(sessionId);
                fetchBotStatus(sessionId, botToggleText, botToggleIcon);
                sessionStatusHandler.postDelayed(this, 5000);
            }
        };

        messageFetchRunnable = new Runnable() {
            @Override
            public void run() {
                fetchMessageDataAndUpdateBadge();
                sessionStatusHandler.postDelayed(this, 60000);
            }
        };

        sessionStatusHandler.post(sessionStatusRunnable);
        sessionStatusHandler.postDelayed(messageFetchRunnable, 0);

        SharedPreferences prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        setBadgeCount(prefs.getInt("notificationcount", 0));

        bellbutton.setOnClickListener(v -> {
            startActivity(new Intent(dashboard.this, NotificationActivity.class));
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });

        boolean isMonitoring = prefs.getBoolean("monitoring_enabled", false);
        monitorSwitch.setChecked(isMonitoring);
        monitorSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("monitoring_enabled", isChecked).apply();
            if (isChecked) startMonitoring();
            else stopMonitoring();
        });

        boolean isBotEnabled = prefs.getBoolean("bot_control_enabled", false);
        botSwitch.setChecked(isBotEnabled);
        botSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("bot_control_enabled", isChecked).apply();
            if (isChecked) startBotWatchdog();
            else stopBotControl();
        });

        if (isMonitoring) startMonitoring();
        if (isBotEnabled) startBotWatchdog();
    }

    private void startMonitoring() {
        ContextCompat.startForegroundService(this, new Intent(this, MonitoringService.class));
        startWatchdogWorker();
    }

    private void stopMonitoring() {
        stopService(new Intent(this, MonitoringService.class));
    }

    private void startBotWatchdog() {
        ContextCompat.startForegroundService(this, new Intent(this, BotControlService.class));
        startWatchdogWorker();
    }

    private void stopBotControl() {
        stopService(new Intent(this, BotControlService.class));
    }

    private void startWatchdogWorker() {
        PeriodicWorkRequest workRequest = new PeriodicWorkRequest.Builder(
                ServiceWatchdogWorker.class, 15, TimeUnit.MINUTES
        ).build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "watchdog_work",
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
        );
    }

    public String getSheetApiUrl() {
        SharedPreferences prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        String sheetId = prefs.getString("googleSheetsId", null);
        String tableName = prefs.getString("tableName", PromptConstants.DEFAULT_TABLE_NAME);
        if (sheetId != null && !sheetId.isEmpty() && !tableName.isEmpty()) {
            return PromptConstants.SHEET_BASE_URL + sheetId + "/" + tableName;
        }
        return null;
    }

    public void setBadgeCount(int count) {
        if (count > 0) {
            badge.setVisibility(View.VISIBLE);
            badge.setText(count > 99 ? "99+" : String.valueOf(count));
        } else {
            badge.setVisibility(View.GONE);
        }
    }

    private void fetchMessageDataAndUpdateBadge() {
        new Thread(() -> {
            try {
                String apiUrl = getSheetApiUrl();
                if (apiUrl == null) return;
                URL url = new URL(apiUrl);
                HttpURLConnection connection = (HttpURLConnection) url.openConnection();
                connection.setRequestMethod("GET");
                connection.connect();
                if (connection.getResponseCode() == 200) {
                    BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                    StringBuilder response = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                    reader.close();
                    connection.disconnect();
                    JSONArray jsonArray = new JSONArray(response.toString());
                    int currentCount = jsonArray.length();
                    SharedPreferences prefs = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
                    boolean hasPrev = prefs.contains("messageCount");
                    int previousCount = prefs.getInt("messageCount", 0);
                    int newMessages = hasPrev ? currentCount - previousCount : currentCount;
                    if (newMessages < 0) newMessages = 0;
                    final int finalNewMessages = newMessages;
                    runOnUiThread(() -> {
                        if (finalNewMessages > 0) {
                            setBadgeCount(finalNewMessages);
                            prefs.edit().putInt("notificationcount", finalNewMessages).apply();
                        }
                        prefs.edit().putInt("messageCount", currentCount).apply();
                    });
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void setupSystemBars() {
        Window window = getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.setStatusBarColor(ContextCompat.getColor(this, R.color.background));
            window.setNavigationBarColor(ContextCompat.getColor(this, R.color.background));
        }
    }

    private void fetchBotStatus(String sessionId, TextView textView, ImageView iconView) {
        new Thread(() -> {
            try {
                URL url = new URL(PromptConstants.BASE_URL + "/api/bot-status/" + sessionId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) result.append(line);
                JSONObject response = new JSONObject(result.toString());
                boolean botActive = response.optBoolean("botActive");
                runOnUiThread(() -> {
                    if (botActive) {
                        textView.setText("Pause bot");
                        iconView.setImageResource(R.drawable.ic_pause);
                    } else {
                        textView.setText("Start bot");
                        iconView.setImageResource(R.drawable.ic_play);
                    }
                });
            } catch (Exception ignored) {
            }
        }).start();
    }

    private void toggleBotStatus(String sessionId, boolean turnOn, TextView textView, ImageView iconView) {
        new Thread(() -> {
            try {
                String endpoint = turnOn ? "bot-on" : "bot-off";
                URL url = new URL(PromptConstants.BASE_URL + "/api/" + endpoint + "/" + sessionId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.connect();
                conn.getInputStream().close();
                runOnUiThread(() -> {
                    if (turnOn) {
                        textView.setText("Pause bot");
                        iconView.setImageResource(R.drawable.ic_pause);
                        Toast.makeText(this, "Bot activated", Toast.LENGTH_SHORT).show();
                    } else {
                        textView.setText("Start bot");
                        iconView.setImageResource(R.drawable.ic_play);
                        Toast.makeText(this, "Bot paused", Toast.LENGTH_SHORT).show();
                    }
                });
            } catch (Exception ignored) {
            }
        }).start();
    }

    private void disconnectSessionAndLogout(String sessionId, ImageView logoutButton, ProgressBar spinner) {
        new Thread(() -> {
            try {
                URL url = new URL(PromptConstants.BASE_URL + "/api/disconnect/" + sessionId);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.connect();
                int responseCode = conn.getResponseCode();
                conn.disconnect();
                runOnUiThread(() -> {
                    if (responseCode == 200) {
                        getSharedPreferences("MyAppPrefs", MODE_PRIVATE).edit().remove("sessionId").apply();
                        Intent intent = new Intent(dashboard.this, MainActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
                        finish();
                    } else {
                        logoutButton.setEnabled(true);
                        logoutButton.setVisibility(View.VISIBLE);
                        spinner.setVisibility(View.GONE);
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    logoutButton.setEnabled(true);
                    logoutButton.setVisibility(View.VISIBLE);
                    spinner.setVisibility(View.GONE);
                });
            }
        }).start();
    }

    private void checkSessionAndUpdateStatus(String sessionId) {
        new Thread(() -> {
            try {
                URL checkUrl = new URL(PromptConstants.BASE_URL + "/api/check-session/" + sessionId);
                HttpURLConnection conn = (HttpURLConnection) checkUrl.openConnection();
                conn.setRequestMethod("GET");
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) result.append(line);
                conn.disconnect();
                JSONObject response = new JSONObject(result.toString());
                isConnectedGlobally = response.optBoolean("isConnected", false);
                runOnUiThread(() -> updateStatusUI(isConnectedGlobally));
            } catch (Exception e) {
                runOnUiThread(() -> {
                    isConnectedGlobally = false;
                    updateStatusUI(false);
                });
            }
        }).start();
    }

    private void updateStatusUI(boolean isConnected) {
        LinearLayout statusContainer = findViewById(R.id.statusContainer);
        View statusDot = findViewById(R.id.statusDot);
        TextView statusTitle = findViewById(R.id.statusTitle);
        TextView statusMessage = findViewById(R.id.statusMessage);
        ImageView statusIcon = findViewById(R.id.statusIcon);
        TextView statusText = findViewById(R.id.statusText);
        LottieAnimationView robotLottie = findViewById(R.id.robotLottie);
        TextView assistantStatusText = findViewById(R.id.assistantStatusText);
        TextView assistantOnlineIndicator = findViewById(R.id.assistantOnlineIndicator);

        if (isConnected) {
            statusContainer.setBackgroundResource(R.drawable.connected_bg);
            statusDot.setBackgroundResource(R.drawable.circle_greenbig);
            statusTitle.setText("Connected");
            statusMessage.setText("WhatsApp is running normally");
            statusIcon.setImageResource(R.drawable.ic_check_circle);
            statusIcon.setColorFilter(Color.parseColor("#81C784"));
            statusText.setText("Active");
            statusText.setTextColor(Color.parseColor("#81C784"));
            robotLottie.setVisibility(View.VISIBLE);
            robotLottie.playAnimation();
            assistantStatusText.setText("Assistant is active and monitoring your WhatsApp");
            assistantOnlineIndicator.setText("Online");
            assistantOnlineIndicator.setTextColor(Color.parseColor("#00FF00"));
        } else {
            statusContainer.setBackgroundResource(R.drawable.disconnected_bg);
            statusDot.setBackgroundResource(R.drawable.circle_red);
            statusTitle.setText("Disconnected");
            statusMessage.setText("WhatsApp is not connected");
            statusIcon.setImageResource(R.drawable.ic_error);
            statusIcon.setColorFilter(Color.parseColor("#FF5252"));
            statusText.setText("Inactive");
            statusText.setTextColor(Color.parseColor("#FF5252"));
            robotLottie.setVisibility(View.VISIBLE);
            robotLottie.pauseAnimation();
            assistantStatusText.setText("Assistant is not running. Please reconnect.");
            assistantOnlineIndicator.setText("Offline");
            assistantOnlineIndicator.setTextColor(Color.parseColor("#FF5252"));
        }
    }

    private void startContinuousAnimations() {
        updateActiveBotsCount(currentActiveBots);
        updateTotalUsersCount(currentTotalUsers);
        updateMessagesHandledCount(currentMessagesHandled);
        activeBotsCountTextView.postDelayed(this::animateActiveBots, 1000);
        totalUsersCountTextView.postDelayed(this::animateTotalUsers, 1500);
        messagesHandledCountTextView.postDelayed(this::animateMessagesHandled, 2000);
    }

    private void animateActiveBots() {
        int newCount = Math.max(0, currentActiveBots + random.nextInt(21) - 10);
        ValueAnimator animator = ValueAnimator.ofInt(currentActiveBots, newCount);
        animator.setDuration(ANIMATION_DURATION);
        animator.addUpdateListener(animation -> updateActiveBotsCount((int) animation.getAnimatedValue()));
        animator.start();
        currentActiveBots = newCount;
        activeBotsCountTextView.postDelayed(this::animateActiveBots, 2000 + random.nextInt(1000));
    }

    private void animateTotalUsers() {
        int newCount = currentTotalUsers + random.nextInt(50) + 50;
        ValueAnimator animator = ValueAnimator.ofInt(currentTotalUsers, newCount);
        animator.setDuration(ANIMATION_DURATION);
        animator.addUpdateListener(animation -> updateTotalUsersCount((int) animation.getAnimatedValue()));
        animator.start();
        currentTotalUsers = newCount;
        totalUsersCountTextView.postDelayed(this::animateTotalUsers, 2500 + random.nextInt(1000));
    }

    private void animateMessagesHandled() {
        int newCount = currentMessagesHandled + random.nextInt(200) + 100;
        ValueAnimator animator = ValueAnimator.ofInt(currentMessagesHandled, newCount);
        animator.setDuration(ANIMATION_DURATION);
        animator.addUpdateListener(animation -> updateMessagesHandledCount((int) animation.getAnimatedValue()));
        animator.start();
        currentMessagesHandled = newCount;
        messagesHandledCountTextView.postDelayed(this::animateMessagesHandled, 3000 + random.nextInt(1000));
    }

    private void updateActiveBotsCount(int count) {
        activeBotsCountTextView.setText(String.valueOf(count));
    }

    private void updateTotalUsersCount(int count) {
        totalUsersCountTextView.setText(String.format("%.1fK", (float) count / 1000));
    }

    private void updateMessagesHandledCount(int count) {
        messagesHandledCountTextView.setText(String.format("%.1fK", (float) count / 1000));
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        sessionStatusHandler.removeCallbacks(sessionStatusRunnable);
        sessionStatusHandler.removeCallbacks(messageFetchRunnable);
    }
}
