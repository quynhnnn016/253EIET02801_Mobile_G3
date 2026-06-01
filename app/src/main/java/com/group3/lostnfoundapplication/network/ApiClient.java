package com.group3.lostnfoundapplication.network;

import com.group3.lostnfoundapplication.BuildConfig;

import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;

import com.group3.lostnfoundapplication.MyApplication;
import com.group3.lostnfoundapplication.utils.SessionManager;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okio.Buffer;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Singleton Retrofit client.
 * Features an OkHttpClient with a custom Interceptor to auto-attach the
 * Firebase Auth JWT token to all outgoing network requests (except on UI thread).
 */
public class ApiClient {

    private static final String TAG = "API_CLIENT";
    
    // Configurable Base URLs.
    // 10.0.2.2: Dùng cho Android Emulator kết nối tới localhost của máy tính
    private static final String EMULATOR_URL = "http://10.0.2.2:3000/api/";
    // IP máy tính hiện tại của bạn trên Wi-Fi (Cập nhật từ ipconfig)
    private static final String PHYSICAL_DEVICE_URL = "http://" + BuildConfig.BACKEND_IP + ":3000/api/";

    private static Retrofit retrofit = null;
    private static ApiService apiService = null;

    /**
     * Dynamically determines the correct base URL based on whether the app
     * is running on an emulator or a physical device.
     */
    private static String getBaseUrl() {
        boolean isEmulator = (android.os.Build.BRAND.startsWith("generic") && android.os.Build.DEVICE.startsWith("generic"))
                || android.os.Build.FINGERPRINT.startsWith("generic")
                || android.os.Build.FINGERPRINT.startsWith("unknown")
                || android.os.Build.HARDWARE.contains("goldfish")
                || android.os.Build.HARDWARE.contains("ranchu")
                || android.os.Build.MODEL.contains("google_sdk")
                || android.os.Build.MODEL.contains("Emulator")
                || android.os.Build.MODEL.contains("Android SDK built for x86")
                || android.os.Build.MANUFACTURER.contains("Genymotion")
                || android.os.Build.PRODUCT.contains("sdk_gphone")
                || android.os.Build.PRODUCT.contains("google_sdk")
                || android.os.Build.PRODUCT.contains("sdk")
                || android.os.Build.PRODUCT.contains("sdk_x86")
                || android.os.Build.PRODUCT.contains("vbox86p")
                || android.os.Build.PRODUCT.contains("emulator")
                || android.os.Build.PRODUCT.contains("simulator");

        if (isEmulator) {
            Log.d(TAG, "System detected Android Emulator. Connecting to local server via loopback: " + EMULATOR_URL);
            return EMULATOR_URL;
        } else {
            Log.d(TAG, "System detected physical device. Connecting to computer IP via Wi-Fi: " + PHYSICAL_DEVICE_URL);
            return PHYSICAL_DEVICE_URL;
        }
    }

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
                    .baseUrl(getBaseUrl())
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

            // Lấy JWT token đã lưu trong bộ nhớ máy (SharedPreferences)
            String jwtToken = SessionManager.getAuthToken(MyApplication.getAppContext());

            if (jwtToken != null && !jwtToken.isEmpty()) {
                Request authenticatedRequest = originalRequest.newBuilder()
                        .header("Authorization", "Bearer " + jwtToken)
                        .build();
                return chain.proceed(authenticatedRequest);
            } else {
                Log.d(TAG, "No JWT token found in SessionManager. Proceeding request without Bearer token.");
            }

            return chain.proceed(originalRequest);
        }
    }

    /**
     * Custom interceptor to log requests (including body) and responses (including body).
     * Useful for debugging API errors like MongoDB validation failures.
     */
    private static class LoggingInterceptor implements Interceptor {
        @NonNull
        @Override
        public Response intercept(@NonNull Chain chain) throws IOException {
            Request request = chain.request();
            long startTime = System.nanoTime();

            // Log request method + URL
            Log.d(TAG, String.format("--> %s %s", request.method(), request.url()));

            // Log request headers
            if (request.headers().size() > 0) {
                Log.d(TAG, "Request Headers: " + request.headers().toString().trim());
            }

            // Log request body (JSON payload)
            RequestBody requestBody = request.body();
            if (requestBody != null) {
                try {
                    Buffer buffer = new Buffer();
                    requestBody.writeTo(buffer);
                    Log.d(TAG, "Request Body: " + buffer.readUtf8());
                } catch (Exception e) {
                    Log.w(TAG, "Could not log request body: " + e.getMessage());
                }
            }

            Response response;
            try {
                response = chain.proceed(request);
            } catch (IOException e) {
                Log.e(TAG, String.format("<-- HTTP FAILED: %s", e.getMessage()));
                throw e;
            }

            long endTime = System.nanoTime();
            double durationMs = (endTime - startTime) / 1e6d;

            // Log response code + time
            Log.d(TAG, String.format("<-- %d %s (%.1fms)", response.code(), response.request().url(), durationMs));

            // Log response body (error details from server) — peek so Retrofit can still read it
            ResponseBody responseBody = response.peekBody(Long.MAX_VALUE);
            if (responseBody != null) {
                String bodyString = responseBody.string();
                if (!bodyString.isEmpty()) {
                    Log.d(TAG, "Response Body: " + bodyString);
                }
            }

            return response;
        }
    }
}
