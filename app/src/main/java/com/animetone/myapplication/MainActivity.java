package com.animetone.myapplication;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.text.method.ScrollingMovementMethod;
import android.view.MotionEvent;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RelativeLayout;
import android.widget.Spinner;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import android.app.AlertDialog;
import android.text.Html;
import android.view.LayoutInflater;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import android.widget.ArrayAdapter;

import com.thecode.aestheticdialogs.AestheticDialog;
import com.thecode.aestheticdialogs.DialogStyle;
import com.thecode.aestheticdialogs.DialogType;

import org.json.JSONObject;

import java.util.List;

public class MainActivity extends AppCompatActivity {

    private EditText geminiApiKey, deepgramApiKey, elevenLabsApiKey, elevenLabsVoiceId, googleSheetsId, promptInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setupSystemBars();

        geminiApiKey = findViewById(R.id.geminiApiKey);
        deepgramApiKey = findViewById(R.id.deepgramApiKey);
        elevenLabsApiKey = findViewById(R.id.elevenApiKey);
        elevenLabsVoiceId = findViewById(R.id.elevenVoiceId);
        googleSheetsId = findViewById(R.id.sheetsId);
        promptInput = findViewById(R.id.promptEditText);

        ImageView geminiInfoIcon = findViewById(R.id.geminiInfoIcon);
        ImageView deepgramInfoIcon = findViewById(R.id.deepgramInfoIcon);
        ImageView elevenInfoIcon = findViewById(R.id.elevenInfoIcon);
        ImageView voiceInfoIcon = findViewById(R.id.voiceInfoIcon);
        ImageView sheetsInfoIcon = findViewById(R.id.sheetsInfoIcon);

        geminiInfoIcon.setOnClickListener(v -> showGeminiInfoDialog());
        deepgramInfoIcon.setOnClickListener(v -> showDeepgramInfoDialog());
        elevenInfoIcon.setOnClickListener(v -> showElevenLabsApiKeyInfoDialog());
        voiceInfoIcon.setOnClickListener(v -> showElevenLabsVoiceIdInfoDialog());
        sheetsInfoIcon.setOnClickListener(v -> showGoogleSheetsIdInfoDialog());

        RelativeLayout continueLayout = findViewById(R.id.continueLayout);
        continueLayout.setOnClickListener(v -> {
            if (!validateFields()) return;
            showLoading();
            saveData();
            new Handler().postDelayed(this::checkOrStartBotSession, 2000);
        });

        Spinner promptDropdown = findViewById(R.id.promptDropdown);
        List<String> promptOptions = new ArrayList<>();
        promptOptions.add("Custom Prompt");
        promptOptions.add("Professional");

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, R.layout.spinner_item, promptOptions);
        adapter.setDropDownViewResource(R.layout.my_spinner_dropdown_item);
        promptDropdown.setAdapter(adapter);

        promptDropdown.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position == 1) {
                    promptInput.setText(PromptConstants.PROFESSIONAL_ASSISTANT_PROMPT);
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                promptInput.setText("");
            }
        });

        promptInput.setMovementMethod(new ScrollingMovementMethod());
        promptInput.setOnTouchListener((v, event) -> {
            if (v.hasFocus()) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
                if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                }
            }
            return false;
        });

        loadData();
    }

    private boolean validateFields() {
        boolean isValid = true;
        if (geminiApiKey.getText().toString().trim().isEmpty()) {
            geminiApiKey.setBackgroundResource(R.drawable.red_border);
            geminiApiKey.requestFocus();
            isValid = false;
        } else {
            geminiApiKey.setBackgroundResource(R.drawable.edit_text_border);
        }
        if (deepgramApiKey.getText().toString().trim().isEmpty()) {
            deepgramApiKey.setBackgroundResource(R.drawable.red_border);
            deepgramApiKey.requestFocus();
            isValid = false;
        } else {
            deepgramApiKey.setBackgroundResource(R.drawable.edit_text_border);
        }
        if (elevenLabsApiKey.getText().toString().trim().isEmpty()) {
            elevenLabsApiKey.setBackgroundResource(R.drawable.red_border);
            elevenLabsApiKey.requestFocus();
            isValid = false;
        } else {
            elevenLabsApiKey.setBackgroundResource(R.drawable.edit_text_border);
        }
        if (elevenLabsVoiceId.getText().toString().trim().isEmpty()) {
            elevenLabsVoiceId.setBackgroundResource(R.drawable.red_border);
            elevenLabsVoiceId.requestFocus();
            isValid = false;
        } else {
            elevenLabsVoiceId.setBackgroundResource(R.drawable.edit_text_border);
        }
        if (googleSheetsId.getText().toString().trim().isEmpty()) {
            googleSheetsId.setBackgroundResource(R.drawable.red_border);
            googleSheetsId.requestFocus();
            isValid = false;
        } else {
            googleSheetsId.setBackgroundResource(R.drawable.edit_text_border);
        }
        if (promptInput.getText().toString().trim().isEmpty()) {
            promptInput.setBackgroundResource(R.drawable.red_border);
            promptInput.requestFocus();
            isValid = false;
        } else {
            promptInput.setBackgroundResource(R.drawable.edit_text_border);
        }
        return isValid;
    }

    private void setupSystemBars() {
        Window window = getWindow();
        window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            window.setStatusBarColor(ContextCompat.getColor(this, R.color.background));
            window.setNavigationBarColor(ContextCompat.getColor(this, R.color.background));
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            window.getDecorView().setSystemUiVisibility(
                    window.getDecorView().getSystemUiVisibility() & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
    }

    private void showInfoDialog(String title, String messageHtml, String defaultValue, boolean hideHead) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View customView = LayoutInflater.from(this).inflate(R.layout.dialog_info, null);
        builder.setView(customView);
        AlertDialog dialog = builder.create();
        TextView titleTextView = customView.findViewById(R.id.dialogTitle);
        TextView messageTextView = customView.findViewById(R.id.dialogMessage);
        ImageView closeButton = customView.findViewById(R.id.dialogCloseButton);
        TextView defaultApiKeyTextView = customView.findViewById(R.id.defaultApiKeyText);
        TextView defaultApiKeyTextHeadView = customView.findViewById(R.id.defapikeyhead);
        titleTextView.setText(title);
        messageTextView.setText(Html.fromHtml(messageHtml));
        defaultApiKeyTextView.setText(defaultValue);
        if (hideHead && defaultApiKeyTextHeadView != null) {
            defaultApiKeyTextHeadView.setVisibility(View.INVISIBLE);
        }
        closeButton.setOnClickListener(v -> dialog.dismiss());
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }
        dialog.show();
    }

    private void showGeminiInfoDialog() {
        showInfoDialog("Get Gemini API Key",
                "Go to Google AI Studio and create an API key.",
                "",
                false);
    }

    private void showDeepgramInfoDialog() {
        showInfoDialog("Get Deepgram API Key",
                "Visit the Deepgram Console and create an API key.",
                "",
                false);
    }

    private void showElevenLabsApiKeyInfoDialog() {
        showInfoDialog("Get ElevenLabs API Key",
                "Visit ElevenLabs profile settings and copy your API key.",
                "",
                false);
    }

    private void showElevenLabsVoiceIdInfoDialog() {
        showInfoDialog("Get ElevenLabs Voice Id",
                "Open Voice Library or VoiceLab and copy the Voice ID.",
                "",
                true);
    }

    private void showGoogleSheetsIdInfoDialog() {
        showInfoDialog("Get Google Sheets ID",
                "Create a Google Sheet and copy the ID from the spreadsheet URL.",
                "",
                true);
    }

    private void saveData() {
        SharedPreferences.Editor editor = getSharedPreferences("MyAppPrefs", MODE_PRIVATE).edit();
        editor.putString("geminiApiKey", geminiApiKey.getText().toString());
        editor.putString("deepgramApiKey", deepgramApiKey.getText().toString());
        editor.putString("elevenLabsApiKey", elevenLabsApiKey.getText().toString());
        editor.putString("elevenLabsVoiceId", elevenLabsVoiceId.getText().toString());
        editor.putString("googleSheetsId", googleSheetsId.getText().toString());
        editor.putString("promptInput", promptInput.getText().toString());
        editor.apply();
    }

    private void loadData() {
        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        geminiApiKey.setText(sharedPreferences.getString("geminiApiKey", ""));
        deepgramApiKey.setText(sharedPreferences.getString("deepgramApiKey", ""));
        elevenLabsApiKey.setText(sharedPreferences.getString("elevenLabsApiKey", ""));
        elevenLabsVoiceId.setText(sharedPreferences.getString("elevenLabsVoiceId", ""));
        googleSheetsId.setText(sharedPreferences.getString("googleSheetsId", ""));
        promptInput.setText(sharedPreferences.getString("promptInput", ""));
    }

    private void checkOrStartBotSession() {
        SharedPreferences sharedPreferences = getSharedPreferences("MyAppPrefs", MODE_PRIVATE);
        String existingSessionId = sharedPreferences.getString("sessionId", "");
        if (!existingSessionId.isEmpty()) {
            new Thread(() -> {
                try {
                    URL checkUrl = new URL(PromptConstants.BASE_URL + "/api/check-session/" + existingSessionId);
                    HttpURLConnection conn = (HttpURLConnection) checkUrl.openConnection();
                    conn.setRequestMethod("GET");
                    BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                    StringBuilder result = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) result.append(line);
                    JSONObject response = new JSONObject(result.toString());
                    boolean isConnected = response.optBoolean("isConnected", false);
                    conn.disconnect();
                    if (isConnected) {
                        goDashBoardActivity(existingSessionId);
                        return;
                    }
                } catch (Exception ignored) {
                }
                startNewBotSession();
            }).start();
        } else {
            startNewBotSession();
        }
    }

    private void startNewBotSession() {
        new Thread(() -> {
            try {
                JSONObject postData = new JSONObject();
                postData.put("geminiApiKey", geminiApiKey.getText().toString());
                postData.put("deepgramApiKey", deepgramApiKey.getText().toString());
                postData.put("elevenLabsApiKey", elevenLabsApiKey.getText().toString());
                postData.put("elevenLabsVoiceId", elevenLabsVoiceId.getText().toString());
                postData.put("googleSheetsId", googleSheetsId.getText().toString());
                postData.put("prompt", promptInput.getText().toString());

                URL url = new URL(PromptConstants.BASE_URL + "/api/start-bot");
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
                conn.setDoOutput(true);
                OutputStream os = conn.getOutputStream();
                os.write(postData.toString().getBytes("UTF-8"));
                os.close();

                BufferedReader reader = new BufferedReader(new InputStreamReader(new BufferedInputStream(conn.getInputStream())));
                StringBuilder result = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) result.append(line);
                JSONObject response = new JSONObject(result.toString());
                String sessionId = response.optString("sessionId");

                if (!sessionId.isEmpty()) {
                    getSharedPreferences("MyAppPrefs", MODE_PRIVATE).edit().putString("sessionId", sessionId).apply();
                    goToQrActivity(sessionId);
                } else {
                    runOnUiThread(() ->
                            new AestheticDialog.Builder(MainActivity.this, DialogStyle.TOASTER, DialogType.ERROR)
                                    .setTitle("Error")
                                    .setMessage("Failed to start bot")
                                    .show()
                    );
                }
                conn.disconnect();
            } catch (Exception e) {
                runOnUiThread(() ->
                        new AestheticDialog.Builder(MainActivity.this, DialogStyle.TOASTER, DialogType.ERROR)
                                .setTitle("Error")
                                .setMessage("Failed to start bot: " + e.getMessage())
                                .show()
                );
            } finally {
                hideLoading();
            }
        }).start();
    }

    private void goDashBoardActivity(String sessionId) {
        runOnUiThread(() -> {
            Intent intent = new Intent(MainActivity.this, dashboard.class);
            intent.putExtra("sessionId", sessionId);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
    }

    private void goToQrActivity(String sessionId) {
        runOnUiThread(() -> {
            Intent intent = new Intent(MainActivity.this, qrActivity.class);
            intent.putExtra("sessionId", sessionId);
            startActivity(intent);
            overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        });
    }

    private void showLoading() {
        runOnUiThread(() -> {
            findViewById(R.id.continueContent).setVisibility(View.GONE);
            findViewById(R.id.loadingLayout).setVisibility(View.VISIBLE);
        });
    }

    private void hideLoading() {
        runOnUiThread(() -> {
            findViewById(R.id.loadingLayout).setVisibility(View.GONE);
            findViewById(R.id.continueContent).setVisibility(View.VISIBLE);
        });
    }
}
