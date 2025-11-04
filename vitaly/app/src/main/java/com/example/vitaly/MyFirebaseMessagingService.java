package com.example.vitaly;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.text.TextUtils;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.example.vitaly.Controller.CuidadorController;
import com.example.vitaly.Controller.FamiliarController;
import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.Controller.FirebaseDataCallback;
import com.example.vitaly.models.Familiar;
import com.example.vitaly.models.Cuidador;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
// import com.google.firebase.messaging.FirebaseMessaging; // ✅ ELIMINADA: Ya no se usa aquí


public class MyFirebaseMessagingService extends FirebaseMessagingService {

    private static final String TAG = "MyFirebaseMsgService";
    private static final String CHANNEL_ID = "sos_alert_channel";
    private static final String CHANNEL_NAME = "Alertas SOS Vitaly";

    private FamiliarController familiarController;
    private CuidadorController cuidadorController;
    private FirebaseAuth mAuth;

    private static final String NOTIFICATION_SOUND_FILENAME = "sos_alert_sound"; // Asegúrate de tener res/raw/sos_alert_sound.mp3

    @Override
    public void onCreate() {
        super.onCreate();
        familiarController = new FamiliarController();
        cuidadorController = new CuidadorController();
        mAuth = FirebaseAuth.getInstance();
        createNotificationChannel();
    }

    @Override
    public void onNewToken(@NonNull String token) {
        Log.d(TAG, "Refreshed token: " + token);
        // sendRegistrationToServer(token); // ✅ ELIMINADA: Ya no se registra FCM Token en DB aquí
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        Log.d(TAG, "From: " + remoteMessage.getFrom());

        if (remoteMessage.getData().size() > 0) {
            Log.d(TAG, "Message data payload: " + remoteMessage.getData());
            String notificationTitle = remoteMessage.getData().get("title");
            String notificationBody = remoteMessage.getData().get("body");
            String alertType = remoteMessage.getData().get("alert_type");
            String abueloRut = remoteMessage.getData().get("abuelo_rut");
            String abueloNombre = remoteMessage.getData().get("abuelo_nombre");

            if ("SOS_ALERT".equals(alertType)) {
                sendSOSNotification(notificationTitle, notificationBody, abueloRut, abueloNombre);
            } else {
                sendDefaultNotification(notificationTitle, notificationBody);
            }
        }

        if (remoteMessage.getNotification() != null && remoteMessage.getData().isEmpty()) {
            Log.d(TAG, "Message Notification Body: " + remoteMessage.getNotification().getBody());
            sendDefaultNotification(remoteMessage.getNotification().getTitle(), remoteMessage.getNotification().getBody());
        }
    }

    // ✅ ELIMINADA: El método sendRegistrationToServer ya no es necesario
    /*
    private void sendRegistrationToServer(String token) {
        // ... (código original de sendRegistrationToServer) ...
    }
    */

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Canal para alertas de emergencia SOS de Vitaly.");
            channel.enableLights(true);
            channel.enableVibration(true);
            channel.setVibrationPattern(new long[]{100, 1000, 500, 1000});

            int soundResourceId = getResources().getIdentifier(NOTIFICATION_SOUND_FILENAME, "raw", getPackageName());
            Uri customSoundUri = null;
            if (soundResourceId != 0) {
                customSoundUri = Uri.parse("android.resource://" + getPackageName() + "/" + soundResourceId);
            }

            if (customSoundUri != null) {
                channel.setSound(customSoundUri, new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
                Log.d(TAG, "Sonido personalizado " + NOTIFICATION_SOUND_FILENAME + " configurado para el canal.");
            } else {
                Uri defaultAlarmSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
                channel.setSound(defaultAlarmSound, new AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build());
                Log.w(TAG, "Sonido personalizado no encontrado (" + NOTIFICATION_SOUND_FILENAME + "), usando sonido de alarma predeterminado.");
            }

            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            if (notificationManager != null) {
                notificationManager.createNotificationChannel(channel);
                Log.d(TAG, "Canal de notificación SOS creado.");
            }
        }
    }

    private void sendSOSNotification(String title, String body, String abueloRut, String abueloNombre) {
        Intent intent = new Intent(this, MonitorActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);

        if (!TextUtils.isEmpty(abueloRut)) {
            intent.putExtra("RUT_ABUELO", abueloRut);
        }
        FirebaseUser currentUser = mAuth.getCurrentUser();
        if (currentUser != null && currentUser.getEmail() != null) {
            final String userEmail = currentUser.getEmail();

            familiarController.obtenerFamiliarPorCorreo(userEmail, new FirebaseDataCallback<Familiar>() {
                @Override
                public void onDataReceived(Familiar familiar) {
                    if (familiar != null && familiar.getRut() != null) {
                        intent.putExtra("ID_USUARIO_LOGEADO", familiar.getRut());
                        intent.putExtra("TIPO_USUARIO_LOGEADO", "familiar");
                        Log.d(TAG, "sendSOSNotification: Receptor es Familiar: " + familiar.getRut());
                        launchNotification(intent, title, body);
                    } else {
                        cuidadorController.obtenerCuidadorPorCorreo(userEmail, new FirebaseDataCallback<Cuidador>() {
                            @Override
                            public void onDataReceived(Cuidador cuidador) {
                                if (cuidador != null && cuidador.getRut() != null) {
                                    intent.putExtra("ID_USUARIO_LOGEADO", cuidador.getRut());
                                    intent.putExtra("TIPO_USUARIO_LOGEADO", "cuidador");
                                    Log.d(TAG, "sendSOSNotification: Receptor es Cuidador: " + cuidador.getRut());
                                    launchNotification(intent, title, body);
                                } else {
                                    Log.w(TAG, "sendSOSNotification: Receptor no es Familiar ni Cuidador. Redirigiendo a LoginActivity.");
                                    Intent loginIntent = new Intent(MyFirebaseMessagingService.this, LoginActivity.class);
                                    loginIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                                    launchNotification(loginIntent, title, body);
                                }
                            }
                            @Override
                            public void onFailure(String errorMessage) {
                                Log.e(TAG, "sendSOSNotification: Fallo al buscar cuidador por correo para redirigir: " + errorMessage);
                                Intent loginIntent = new Intent(MyFirebaseMessagingService.this, LoginActivity.class);
                                loginIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                                launchNotification(loginIntent, title, body);
                            }
                        });
                    }
                }
                @Override
                public void onFailure(String errorMessage) {
                    Log.e(TAG, "sendSOSNotification: Fallo al buscar familiar por correo para redirigir: " + errorMessage);
                    cuidadorController.obtenerCuidadorPorCorreo(userEmail, new FirebaseDataCallback<Cuidador>() {
                        @Override
                        public void onDataReceived(Cuidador cuidador) {
                            if (cuidador != null && cuidador.getRut() != null) {
                                intent.putExtra("ID_USUARIO_LOGEADO", cuidador.getRut());
                                intent.putExtra("TIPO_USUARIO_LOGEADO", "cuidador");
                                Log.d(TAG, "sendSOSNotification: Receptor es Cuidador (después de fallo familiar): " + cuidador.getRut());
                                launchNotification(intent, title, body);
                            } else {
                                Log.w(TAG, "sendSOSNotification: Receptor no es Familiar ni Cuidador (después de fallo familiar). Redirigiendo a LoginActivity.");
                                Intent loginIntent = new Intent(MyFirebaseMessagingService.this, LoginActivity.class);
                                loginIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                                launchNotification(loginIntent, title, body);
                            }
                        }
                        @Override
                        public void onFailure(String errorMessage) {
                            Log.e(TAG, "sendSOSNotification: Fallo al buscar cuidador por correo para redirigir (después de fallo familiar): " + errorMessage);
                            Intent loginIntent = new Intent(MyFirebaseMessagingService.this, LoginActivity.class);
                            loginIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                            launchNotification(loginIntent, title, body);
                        }
                    });
                }
            });
        } else {
            Log.w(TAG, "sendSOSNotification: No hay usuario autenticado en el dispositivo receptor. Redirigiendo a LoginActivity.");
            Intent loginIntent = new Intent(this, LoginActivity.class);
            loginIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            launchNotification(loginIntent, title, body);
        }
    }

    private void launchNotification(Intent intent, String title, String body) {
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0 /* Request code */, intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE); // FLAG_IMMUTABLE para Android S+

        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title != null ? title : "Alerta SOS Vitaly")
                .setContentText(body != null ? body : "Tu abuelo ha presionado el botón de ayuda.")
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setDefaults(NotificationCompat.DEFAULT_VIBRATE);

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            notificationManager.notify(0 /* ID of notification */, notificationBuilder.build());
        }
    }

    private void sendDefaultNotification(String title, String body) {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent,
                PendingIntent.FLAG_ONE_SHOT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder notificationBuilder = new NotificationCompat.Builder(this, "default_notification_channel")
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title != null ? title : "Notificación Vitaly")
                .setContentText(body != null ? body : "Tienes una nueva notificación.")
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManager notificationManager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        if (notificationManager != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                NotificationChannel defaultChannel = new NotificationChannel(
                        "default_notification_channel",
                        "Notificaciones Generales",
                        NotificationManager.IMPORTANCE_DEFAULT);
                notificationManager.createNotificationChannel(defaultChannel);
            }
            notificationManager.notify(1, notificationBuilder.build());
        }
    }
}