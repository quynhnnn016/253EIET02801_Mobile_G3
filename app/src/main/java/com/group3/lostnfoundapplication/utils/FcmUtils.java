package com.group3.lostnfoundapplication.utils;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.util.Log;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.network.ApiClient;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Helpers for Firebase Cloud Messaging.
 *
 * <p>Every entry point first checks {@link #isFirebaseAvailable(Context)} —
 * when the app was built without {@code google-services.json} the Firebase SDK
 * is not initialized and all FCM features silently no-op, so the rest of the
 * app keeps working.</p>
 *
 * <p>Flow:
 * <ul>
 *   <li>App start → {@link #ensureNotificationChannel(Context)} +
 *       {@link #subscribeToBroadcastTopic(Context)} (mọi thiết bị cài app đều
 *       nhận broadcast "ALL", kể cả guest).</li>
 *   <li>Login OK → {@link #registerDeviceToken(Context)} gửi token lên server
 *       để admin có thể broadcast CHỌN LỌC theo user.</li>
 *   <li>Logout → {@link #unregisterDeviceToken(Context)} gỡ token khỏi user
 *       trên server (thiết bị vẫn nhận broadcast ALL qua topic).</li>
 * </ul></p>
 */
public final class FcmUtils {

    private static final String TAG = "FcmUtils";

    /** Phải khớp FCM_TOPIC_ALL_CUSTOMERS phía server NestJS. */
    public static final String TOPIC_ALL_CUSTOMERS = "all-customers";

    /** Notification channel dùng cho broadcast/marketing. */
    public static final String CHANNEL_ID = "broadcast";

    private FcmUtils() {}

    /** True nếu app build kèm google-services.json và Firebase đã init. */
    public static boolean isFirebaseAvailable(Context context) {
        return !FirebaseApp.getApps(context.getApplicationContext()).isEmpty();
    }

    /** Tạo notification channel (idempotent — gọi thoải mái mỗi lần app start). */
    public static void ensureNotificationChannel(Context context) {
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null) return;
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.fcm_channel_name),
                NotificationManager.IMPORTANCE_HIGH);
        channel.setDescription(context.getString(R.string.fcm_channel_desc));
        nm.createNotificationChannel(channel);
    }

    /** Subscribe topic broadcast-all — gọi khi app khởi động. */
    public static void subscribeToBroadcastTopic(Context context) {
        if (!isFirebaseAvailable(context)) {
            Log.w(TAG, "Firebase not available — skip topic subscribe");
            return;
        }
        FirebaseMessaging.getInstance().subscribeToTopic(TOPIC_ALL_CUSTOMERS)
                .addOnCompleteListener(task -> Log.d(TAG,
                        "Topic subscribe " + (task.isSuccessful() ? "OK" : "FAILED")));
    }

    /**
     * Lấy FCM token hiện tại và đăng ký với server (POST /me/device-token).
     * Gọi sau khi login thành công (đã có JWT trong SessionManager).
     */
    public static void registerDeviceToken(Context context) {
        if (!isFirebaseAvailable(context)) {
            Log.w(TAG, "Firebase not available — skip token registration");
            return;
        }
        if (!SessionManager.isLoggedIn(context)) return;

        final Context app = context.getApplicationContext();
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) {
                Log.w(TAG, "getToken failed", task.getException());
                return;
            }
            uploadToken(app, task.getResult());
        });
    }

    /** Gửi token lên server — cũng được gọi từ onNewToken của messaging service. */
    public static void uploadToken(Context context, String token) {
        if (!SessionManager.isLoggedIn(context)) return;
        Map<String, String> body = new HashMap<>();
        body.put("token", token);
        body.put("platform", "android");
        ApiClient.getService().registerDeviceToken(body)
                .enqueue(new Callback<Map<String, Object>>() {
                    @Override
                    public void onResponse(Call<Map<String, Object>> call,
                                           Response<Map<String, Object>> response) {
                        Log.d(TAG, "Device token registered: HTTP " + response.code());
                    }

                    @Override
                    public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                        Log.w(TAG, "Device token registration failed", t);
                    }
                });
    }

    /**
     * Gỡ token khỏi user trên server. Gọi TRƯỚC khi SessionManager.clear().
     * JWT được chụp lại ngay lập tức và gửi kèm request tường minh, vì
     * SessionManager có thể đã bị clear trước khi request async kịp chạy.
     * Thiết bị vẫn nhận broadcast ALL qua topic.
     */
    public static void unregisterDeviceToken(Context context) {
        if (!isFirebaseAvailable(context) || !SessionManager.isLoggedIn(context)) return;

        final String bearer = "Bearer " + SessionManager.getAuthToken(context);
        FirebaseMessaging.getInstance().getToken().addOnCompleteListener(task -> {
            if (!task.isSuccessful() || task.getResult() == null) return;
            Map<String, String> body = new HashMap<>();
            body.put("token", task.getResult());
            ApiClient.getService().unregisterDeviceToken(bearer, body)
                    .enqueue(new Callback<Map<String, Object>>() {
                        @Override
                        public void onResponse(Call<Map<String, Object>> call,
                                               Response<Map<String, Object>> response) {
                            Log.d(TAG, "Device token unregistered: HTTP " + response.code());
                        }

                        @Override
                        public void onFailure(Call<Map<String, Object>> call, Throwable t) {
                            Log.w(TAG, "Device token unregister failed", t);
                        }
                    });
        });
    }
}
