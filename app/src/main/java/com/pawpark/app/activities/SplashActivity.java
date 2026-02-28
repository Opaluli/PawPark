package com.pawpark.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

// Official Google Gemini SDK imports
import com.google.ai.client.generativeai.GenerativeModel;
import com.google.ai.client.generativeai.java.GenerativeModelFutures;
import com.google.ai.client.generativeai.type.Content;
import com.google.ai.client.generativeai.type.GenerateContentResponse;
import com.google.common.util.concurrent.FutureCallback;
import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;

import com.pawpark.app.BuildConfig;
import com.pawpark.app.R;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * {@code SplashActivity}
 *
 * <p>This activity serves as the splash screen for the PawPark app. It uses the official
 * Google Generative AI SDK (Gemini) to fetch a short tip about walking a dog in a park.
 * The tip is displayed briefly before navigating to the main activity.</p>
 *
 * <p>This implementation demonstrates how to use the Gemini SDK with asynchronous callbacks
 * and how to safely update the UI after a background operation.</p>
 */
public class SplashActivity extends AppCompatActivity {

    private static final String TAG = "SplashActivity";
    private TextView tvAiTip;
    private static final String MODEL_NAME = "gemini-2.5-flash-lite";

    /**
     * Called when the activity is first created.
     * Initializes the layout and triggers the Gemini model call.
     *
     * @param savedInstanceState the previously saved instance state (if any)
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        tvAiTip = findViewById(R.id.tvAiTip);

        // Start Gemini SDK request
        callGeminiOfficialSDK();
    }

    /**
     * Initializes and executes a text generation request using the official Google Gemini SDK.
     *
     * <p>This method runs the request asynchronously using a background executor to avoid
     * performing network operations on the UI thread. The generated response is then handled
     * via a callback.</p>
     */
    private void callGeminiOfficialSDK() {
        try {
            // 1. Initialize the model using the API key from BuildConfig
            GenerativeModel gm = new GenerativeModel(MODEL_NAME, BuildConfig.GEMINI_API_KEY);
            GenerativeModelFutures model = GenerativeModelFutures.from(gm);

            // 2. Create the text prompt
            Content content = new Content.Builder()
                    .addText("Write one short tip of up to 10 words about walking a dog in a park.")
                    .build();

            // 3. Execute on background thread (network calls are not allowed on the UI thread)
            Executor executor = Executors.newSingleThreadExecutor();
            ListenableFuture<GenerateContentResponse> response = model.generateContent(content);

            // 4. Listen for the result asynchronously
            Futures.addCallback(response, new FutureCallback<GenerateContentResponse>() {
                @Override
                public void onSuccess(GenerateContentResponse result) {
                    // Success: SDK automatically parses the JSON response
                    String tip = result.getText();
                    handleResult(tip != null ? tip.trim() : null);
                }

                @Override
                public void onFailure(Throwable t) {
                    // Failure: handle issues such as network errors or invalid API key
                    Log.e(TAG, "Gemini SDK Error: " + t.getMessage());
                    handleResult(null);
                }
            }, executor);

        } catch (Exception e) {
            Log.e(TAG, "SDK Initialization Failed: " + e.getMessage());
            handleResult(null);
        }
    }

    /**
     * Handles the result of the AI-generated response.
     * Updates the UI with the retrieved tip or a default message, then transitions
     * to the main activity after a short delay.
     *
     * @param tip the generated tip from Gemini; may be null if the request failed
     */
    private void handleResult(String tip) {
        new Handler(Looper.getMainLooper()).post(() -> {
            if (tip != null && !tip.isEmpty()) {
                tvAiTip.setText(tip);
            } else {
                tvAiTip.setText("Remember to always bring waste bags and plenty of water!");
            }

            // Move to the main screen after a short delay
            new Handler().postDelayed(() -> {
                startActivity(new Intent(SplashActivity.this, MainActivity.class));
                finish();
            }, 3500);
        });
    }
}
