package com.group3.lostnfoundapplication.network;

import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GetTokenResult;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Singleton Retrofit client.
 * Features an OkHttpClient with a custom Interceptor to auto-attach the
 * Firebase Auth JWT token to all outgoing network requests (except on UI thread).
 */
public class ApiClient {

    private static final String TAG = "API_CLIENT";
    
    // Configurable Base URL.
    // 10.0.2.2: Dùng cho Android Emulator
    // 192.168.1.17: Dùng cho điện thoại thật (IP máy tính của bạn)
    //private static final String BASE_URL = "http://10.0.2.2:3000/api/";
    private static final String BASE_URL = "http://192.168.1.17:3000/api/";

    private static Retrofit retrofit = null;
    private static ApiService apiService = null;

    private ApiClient() {
        // Prevent instantiation
    }

    /**
     * Retrieves the singleton instance of the Retrofit client.
     */
    public static synchronized Retrofit getClient() {
        if (retrofit == null) {
            OkHttpClient okHttpClient = new OkHttpClient.Builder()
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(15, TimeUnit.SECONDS)
                    .addInterceptor(new AuthTokenInterceptor())
                    .addInterceptor(new LoggingInterceptor())
                    .build();

            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(okHttpClient)
                    .addConverterFactory(GsonConverterFactory.create())
                    .build();
        }
        return retrofit;
    }

    /**
     * Convenience method to get the singleton ApiService directly.
     */
    public static synchronized ApiService getService() {
        if (apiService == null) {
            apiService = getClient().create(ApiService.class);
        }
        return apiService;
    }

    /**
     * Interceptor to dynamically inject the Firebase JWT token as a Bearer Auth header.
     */
    private static class AuthTokenInterceptor implements Interceptor {
        @NonNull
        @Override
        public Response intercept(@NonNull Chain chain) throws IOException {
            Request originalRequest = chain.request();

            // Skip token fetch if called on the main thread to avoid blocking UI (OkHttp runs on background thread by default)
            if (Looper.myLooper() == Looper.getMainLooper()) {
                Log.w(TAG, "AuthTokenInterceptor triggered on Main Thread! Skipping token fetch.");
                return chain.proceed(originalRequest);
            }

            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
            if (user != null) {
                try {
                    // Synchronously await the ID token from Firebase (safe because we are on a background thread)
                    GetTokenResult tokenResult = Tasks.await(user.getIdToken(false));
                    String idToken = tokenResult.getToken();

                    if (idToken != null && !idToken.isEmpty()) {
                        Request authenticatedRequest = originalRequest.newBuilder()
                                .header("Authorization", "Bearer " + idToken)
                                .build();
                        return chain.proceed(authenticatedRequest);
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Failed to fetch Firebase JWT ID Token synchronously", e);
                }
            } else {
                Log.d(TAG, "No Firebase user authenticated. Proceeding request without Bearer token.");
            }

            return chain.proceed(originalRequest);
        }
    }

    /**
     * Custom interceptor to log requests and response codes in Android Logcat.
     */
    private static class LoggingInterceptor implements Interceptor {
        @NonNull
        @Override
        public Response intercept(@NonNull Chain chain) throws IOException {
            Request request = chain.request();
            long startTime = System.nanoTime();

            Log.d(TAG, String.format("--> Sending request: %s %s", request.method(), request.url()));
            if (request.headers().size() > 0) {
                Log.d(TAG, "Headers: " + request.headers().toString().trim());
            }

            Response response;
            try {
                response = chain.proceed(request);
            } catch (IOException e) {
                Log.e(TAG, String.format("<-- HTTP FAILED for %s %s: %s", request.method(), request.url(), e.getMessage()));
                throw e;
            }

            long endTime = System.nanoTime();
            double durationMs = (endTime - startTime) / 1e6d;

            Log.d(TAG, String.format("<-- Received response (%d) for %s in %.1fms", response.code(), response.request().url(), durationMs));
            return response;
        }
    }
}
