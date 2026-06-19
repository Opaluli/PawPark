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

import java.util.Random;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * {@code SplashActivity}
 *
 * <p>This activity serves as the splash screen for the PawPark app. It uses the official
 * Google Generative AI SDK (Gemini) to fetch a short tip about walking a dog in a park.</p>
 */
public class SplashActivity extends AppCompatActivity {

    private static final String TAG = "SplashActivity";
    private TextView tvAiTip;
    private static final String MODEL_NAME = "gemini-2.5-flash-lite"; // Stable model recommendation
    
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private boolean isNavigating = false;

    // Fallback tips for when AI is unavailable
    private static final String[] FALLBACK_TIPS = {
            "Remember to always bring waste bags and plenty of water!",
            "Always keep your dog on a leash when required.",
            "Watch your dog's body language for signs of stress.",
            "Make sure your dog is up to date on vaccinations.",
            "Avoid the park during the hottest parts of the day.",
            "Respect other dogs' space and ask before approaching.",
            "Check for ticks after every walk in the park.",
            "Training treats help reinforce good behavior in public.",
            "Keep an eye on the weather to avoid sudden storms.",
            "Always verify that park gates are closed behind you."
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        tvAiTip = findViewById(R.id.tvAiTip);

        // Start Gemini SDK request
        callGeminiOfficialSDK();
    }

    private void callGeminiOfficialSDK() {
        try {
            GenerativeModel gm = new GenerativeModel(MODEL_NAME, BuildConfig.GEMINI_API_KEY);
            GenerativeModelFutures model = GenerativeModelFutures.from(gm);

            Content content = new Content.Builder()
                    .addText("Write one short tip of up to 10 words about walking a dog in a park.")
                    .build();

            Executor executor = Executors.newSingleThreadExecutor();
            ListenableFuture<GenerateContentResponse> response = model.generateContent(content);

            Futures.addCallback(response, new FutureCallback<GenerateContentResponse>() {
                @Override
                public void onSuccess(GenerateContentResponse result) {
                    String tip = result.getText();
                    handleResult(tip != null ? tip.trim() : null);
                }

                @Override
                public void onFailure(Throwable t) {
                    Log.e(TAG, "Gemini SDK Error: " + t.getMessage());
                    handleResult(null);
                }
            }, executor);

        } catch (Exception e) {
            Log.e(TAG, "SDK Initialization Failed: " + e.getMessage());
            handleResult(null);
        }
    }

    private void handleResult(String tip) {
        mainHandler.post(() -> {
            if (tip != null && !tip.isEmpty()) {
                tvAiTip.setText(tip);
            } else {
                // Pick a random tip from our local list
                String randomTip = FALLBACK_TIPS[new Random().nextInt(FALLBACK_TIPS.length)];
                tvAiTip.setText(randomTip);
            }

            // Move to the main screen after a short delay
            mainHandler.postDelayed(this::navigateToMain, 3500);
        });
    }

    private void navigateToMain() {
        if (!isFinishing() && !isNavigating) {
            isNavigating = true;
            startActivity(new Intent(SplashActivity.this, MainActivity.class));
            finish(); 
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clear handler to prevent memory leaks or background navigation
        mainHandler.removeCallbacksAndMessages(null);
    }
}
