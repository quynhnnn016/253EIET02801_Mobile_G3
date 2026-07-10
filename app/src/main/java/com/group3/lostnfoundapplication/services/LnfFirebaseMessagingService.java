package com.group3.lostnfoundapplication.services;

import android.Manifest;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.content.ContextCompat;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.group3.lostnfoundapplication.MainActivity;
import com.group3.lostnfoundapplication.R;
import com.group3.lostnfoundapplication.utils.FcmUtils;

/**
 * Receives FCM push messages (broadcast marketing / notifications sent by
 * ADMIN from the Admin Website or the mobile app) and shows them as system
 * notifications. Also keeps the server's device-token registry fresh when
 * FCM rotates the token.
 */
public class LnfFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "LnfFcmService";

    /** FCM rotated the device token → re-register it for the signed-in user. */
    @Override
    public void onNewToken(@NonNull String token) {
        Log.d(TAG, "FCM token rotated");
        FcmUtils.uploadToken(getApplicationContext(), token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        // Title/body: ưu tiên notification payload, fallback sang data payload
        String title = null;
        String body = null;
        if (remoteMessage.getNotification() != null) {
            title = remoteMessage.getNotification().getTitle();
            body  = remoteMessage.getNotification().getBody();
        }
        if (title == null) title = remoteMessage.getData().get("title");
        if (body  == null) body  = remoteMessage.getData().get("message");
        if (title == null && body == null) return;

        Log.d(TAG, "Broadcast received: " + title);
        showNotification(title, body);
    }

    private void showNotification(String title, String body) {
        // Android 13+ cần POST_NOTIFICATIONS runtime permission
        if (android.os.Build.VERSION.SDK_INT >= 33
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                   != PackageManager.PERMISSION_GRANTED) {
            Log.w(TAG, "POST_NOTIFICATIONS not granted — cannot show notification");
            return;
        }

        FcmUtils.ensureNotificationChannel(this);

        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder =
                new NotificationCompat.Builder(this, FcmUtils.CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle(title != null ? title : getString(R.string.app_name))
                        .setContentText(body)
                        .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                        .setAutoCancel(true)
                        .setPriority(NotificationCompat.PRIORITY_HIGH)
                        .setContentIntent(pendingIntent);

        NotificationManager nm = getSystemService(NotificationManager.class);
        if (nm != null) {
            // ID theo thời gian để các broadcast không đè lên nhau
            nm.notify((int) (System.currentTimeMillis() % Integer.MAX_VALUE), builder.build());
        }
    }
}
