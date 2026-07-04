package com.group3.lostnfoundapplication.network;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.group3.lostnfoundapplication.BuildConfig;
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
 * Auto-attaches the NestJS JWT (from SessionManager) to every outgoing request.
 */
public class ApiClient {

    private static final String TAG = "API_CLIENT";
    private static Context appContext;
    
    // Configurable Base URLs.
    // 10.0.2.2: Dùng cho Android Emulator kết nối tới localhost của máy tính
    private static final String EMULATOR_URL = "http://10.0.2.2:3000/api/";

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
            // Đọc IP máy tính từ local.properties được tiêm vào ứng dụng qua Gradle để tránh xung đột Git giữa các máy!
            String localIp = com.group3.lostnfoundapplication.BuildConfig.LOCAL_IP;
            String physicalDeviceUrl = "http://" + localIp + ":3000/api/";
            Log.d(TAG, "System detected physical device. Connecting to computer dynamic IP via local.properties: " + physicalDeviceUrl);
            return physicalDeviceUrl;
        }
    }

    /**
     * The bare server origin (no "/api/" suffix), e.g. "http://10.0.2.2:3000/".
     * Used by {@link com.group3.lostnfoundapplication.network.SocketManager} to
     * connect to the Socket.IO "/chat" namespace, which lives outside the
     * NestJS global "api" HTTP prefix.
     */
    public static String getServerBaseUrl() {
        String apiUrl = getBaseUrl();
        return apiUrl.endsWith("api/") ? apiUrl.substring(0, apiUrl.length() - 4) : apiUrl;
    }

    private ApiClient() {}

    /** Must be called once in Application.onCreate() or MainActivity.onCreate(). */
    public static void init(Context context) {
        appContext = context.getApplicationContext();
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
     * Interceptor that injects the NestJS JWT (stored by SessionManager after login)
     * as a Bearer Authorization header on every outgoing request.
     */
    private static class AuthTokenInterceptor implements Interceptor {
        @NonNull
        @Override
        public Response intercept(@NonNull Chain chain) throws IOException {
            Request originalRequest = chain.request();

            if (appContext == null) {
                Log.w(TAG, "ApiClient not initialised — call ApiClient.init(context) in MainActivity.");
                return chain.proceed(originalRequest);
            }

            // Read the live JWT from utils.SessionManager — that is where
            // LoginActivity actually stores it (setAuthToken). The legacy
            // network.SessionManager is never populated, so reading it here left
            // every protected request unauthenticated (→ 401).
            String token = com.group3.lostnfoundapplication.utils.SessionManager.getAuthToken(appContext);
            if (token != null && !token.isEmpty()) {
                Log.d(TAG, "✅ Token found (" + token.length() + " chars), attaching to: " + originalRequest.url());
                Request authenticated = originalRequest.newBuilder()
                        .header("Authorization", "Bearer " + token)
                        .build();
                Response response = chain.proceed(authenticated);
                // A 401 on a request that DID carry a token means the token is
                // expired/invalid. Clear the stale session so the app stops
                // reusing a dead token and the auth guards prompt a fresh login.
                if (response.code() == 401) {
                    Log.w(TAG, "⚠️ 401 with attached token — session expired. Clearing session.");
                    com.group3.lostnfoundapplication.utils.SessionManager.clear(appContext);
                }
                return response;
            }

            Log.e(TAG, "❌ NO TOKEN in SessionManager — request will be unauthorized: " + originalRequest.url());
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
