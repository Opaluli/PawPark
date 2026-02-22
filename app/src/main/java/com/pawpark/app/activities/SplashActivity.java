package com.pawpark.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

import com.pawpark.app.BuildConfig;
import com.pawpark.app.R;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * SplashActivity is the entry point of the PawPark application.
 *
 * <p>On launch, it fetches a short AI-generated dog park tip from the Gemini API
 * and displays it to the user. After a brief delay, the user is automatically
 * navigated to {@link MainActivity}.</p>
 *
 * <p>Network operations are performed on a background thread using
 * {@link ExecutorService} to avoid blocking the main (UI) thread.</p>
 */
public class SplashActivity extends AppCompatActivity {

    private static final String TAG = "SplashActivity";

    /** Gemini API endpoint. The key is injected at compile-time via Gradle/BuildConfig. */
    private static final String API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-lite:generateContent?key="
                    + BuildConfig.GEMINI_API_KEY;

    /** Duration (ms) the splash screen is shown after the AI tip is loaded. */
    private static final int SPLASH_DELAY_MS = 3500;

    /** Connection timeout in milliseconds to prevent indefinite thread blocking. */
    private static final int TIMEOUT_MS = 10_000;

    /** Fallback tip shown when the API call fails for any reason. */
    private static final String FALLBACK_TIP =
            "Remember to always bring waste bags and plenty of water!";

    private TextView tvAiTip;

    /**
     * Class-level handler tied to the main looper.
     * Kept as a field so pending callbacks can be cancelled in {@link #onDestroy()}.
     */
    private final Handler handler = new Handler(Looper.getMainLooper());

    /**
     * Reference to the delayed navigation callback.
     * Stored so it can be cancelled if the Activity is destroyed before it fires.
     */
    private Runnable navigateRunnable;

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        tvAiTip = findViewById(R.id.tvAiTip);
        fetchAiTip();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Cancel any pending navigation callback to prevent memory leaks
        // and stale startActivity() calls after the Activity is gone.
        if (navigateRunnable != null) {
            handler.removeCallbacks(navigateRunnable);
        }
    }

    // -------------------------------------------------------------------------
    // AI Tip Logic
    // -------------------------------------------------------------------------

    /**
     * Fetches a short dog-park tip from the Gemini AI API on a background thread,
     * then updates the UI and schedules navigation to {@link MainActivity}.
     *
     * <p>If the API key is missing, the HTTP request fails, or JSON parsing fails,
     * the method falls back to {@link #FALLBACK_TIP} without crashing.</p>
     */
    private void fetchAiTip() {
        ExecutorService executor = Executors.newSingleThreadExecutor();

        executor.execute(() -> {
            String aiResult;
            HttpURLConnection conn = null;

            try {
                // BuildConfig string constants are never null — only check for empty
                // (which happens when the key was not injected via local.properties).
                if (BuildConfig.GEMINI_API_KEY.isEmpty()) {
                    throw new IllegalStateException(
                            "GEMINI_API_KEY is missing. Add it to local.properties.");
                }

                // Build the JSON request body safely to avoid malformed JSON
                // if the prompt ever contains quotes or special characters.
                String prompt = "Write one short tip (up to 10 words) about visiting a dog park."
                        + " Respond only with the tip in English.";
                String requestBody = new JSONObject()
                        .put("contents", new JSONArray()
                                .put(new JSONObject()
                                        .put("parts", new JSONArray()
                                                .put(new JSONObject()
                                                        .put("text", prompt)))))
                        .toString();

                // Open and configure the connection
                conn = (HttpURLConnection) new URL(API_URL).openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; utf-8");
                conn.setRequestProperty("Accept", "application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(TIMEOUT_MS);
                conn.setReadTimeout(TIMEOUT_MS);

                // Write the request payload
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(requestBody.getBytes(StandardCharsets.UTF_8));
                }

                // Inspect the response code before reading the body
                int responseCode = conn.getResponseCode();
                Log.d(TAG, "HTTP response code: " + responseCode);

                if (responseCode == HttpURLConnection.HTTP_OK) {
                    // Success — parse the AI-generated text from the JSON response
                    StringBuilder response = new StringBuilder();
                    try (BufferedReader br = new BufferedReader(
                            new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = br.readLine()) != null) {
                            response.append(line.trim());
                        }
                    }

                    aiResult = new JSONObject(response.toString())
                            .getJSONArray("candidates")
                            .getJSONObject(0)
                            .getJSONObject("content")
                            .getJSONArray("parts")
                            .getJSONObject(0)
                            .getString("text");

                } else {
                    // Failure — read the error stream to surface the real cause in Logcat
                    StringBuilder errorBody = new StringBuilder();
                    try (BufferedReader errBr = new BufferedReader(
                            new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                        String line;
                        while ((line = errBr.readLine()) != null) {
                            errorBody.append(line.trim());
                        }
                    }
                    Log.e(TAG, "Gemini API error " + responseCode + ": " + errorBody);
                    throw new Exception("Server returned HTTP " + responseCode);
                }

            } catch (Exception e) {
                // Pass the full exception object (not just getMessage()) so the
                // stack trace appears in Logcat — easier to diagnose.
                Log.e(TAG, "AI fetch failed — showing fallback tip", e);
                aiResult = FALLBACK_TIP;
            } finally {
                // Always release the connection, even if an exception was thrown.
                if (conn != null) conn.disconnect();
            }

            final String finalResult = aiResult.replace("\n", "").trim();

            // Switch back to the main thread to update the UI
            handler.post(() -> {
                tvAiTip.setText(finalResult);

                // Reuse the class-level handler (avoids deprecated no-arg constructor)
                // and store the Runnable so it can be cancelled in onDestroy().
                navigateRunnable = () -> {
                    startActivity(new Intent(SplashActivity.this, MainActivity.class));
                    finish();
                };
                handler.postDelayed(navigateRunnable, SPLASH_DELAY_MS);
            });
        });

        // Shut down the executor after submitting the task — the task
        // will still complete, but the thread is freed once it finishes.
        executor.shutdown();
    }
}
