package com.fasteatapp.service;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;

import com.fasteatapp.R;
import com.fasteatapp.ui.estudiante.MenuActivity;
import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;

public class FastEatMessagingService extends FirebaseMessagingService {

    private static final String CHANNEL_ID = "fasteat_pedidos_live_channel";
    private static final int NOTIF_ID_PEDIDO_ACTIVO = 2026;

    @Override
    public void onMessageReceived(@NonNull RemoteMessage remoteMessage) {
        super.onMessageReceived(remoteMessage);

        String titulo = "FastEat - Actualización de Pedido";
        String cuerpo = "Tu orden ha cambiado de estatus.";

        if (remoteMessage.getNotification() != null) {
            if (remoteMessage.getNotification().getTitle() != null) {
                titulo = remoteMessage.getNotification().getTitle();
            }
            if (remoteMessage.getNotification().getBody() != null) {
                cuerpo = remoteMessage.getNotification().getBody();
            }
        } else if (!remoteMessage.getData().isEmpty()) {
            if (remoteMessage.getData().containsKey("title")) {
                titulo = remoteMessage.getData().get("title");
            }
            if (remoteMessage.getData().containsKey("body")) {
                cuerpo = remoteMessage.getData().get("body");
            }
        }

        mostrarNotificacionLocal(this, titulo, cuerpo);
    }

    @Override
    public void onNewToken(@NonNull String token) {
        super.onNewToken(token);
    }

    private static void asegurarCanal(NotificationManager manager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Seguimiento en Vivo FastEat",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Muestra el estado de tu pedido en pantalla de bloqueo y cápsula superior");
            channel.setLockscreenVisibility(NotificationCompat.VISIBILITY_PUBLIC);
            channel.enableLights(true);
            channel.setLightColor(Color.parseColor("#FF6600"));
            channel.enableVibration(true);
            manager.createNotificationChannel(channel);
        }
    }

    // Sobrecarga compatible
    public static void mostrarProgresoPedido(Context context, String folio, String cliente, String estatus) {
        mostrarProgresoPedido(context, folio, cliente, estatus, 0);
    }

    /**
     * Actualiza la notificación en vivo de cada pedido (Recibido -> Preparando -> Listo -> Entregado)
     * para pantalla de bloqueo y cápsula superior / Dynamic Island.
     */
    public static void mostrarProgresoPedido(Context context, String folio, String cliente, String estatus, int minutosEstimados) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        asegurarCanal(manager);

        int notifId = folio != null ? folio.hashCode() : NOTIF_ID_PEDIDO_ACTIVO;

        Intent intent = new Intent(context, MenuActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, notifId, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        String titulo;
        String mensaje;
        int progreso;
        boolean enCurso;
        int colorAcento;

        switch (estatus) {
            case "preparando":
                titulo = "Preparando Pedido #" + folio;
                if (minutosEstimados > 0) {
                    mensaje = cliente + " • Cocina preparando (~" + minutosEstimados + " min)";
                } else {
                    mensaje = cliente + " • Cocina está preparando tus alimentos";
                }
                progreso = 65;
                enCurso = true;
                colorAcento = Color.parseColor("#2563EB");
                break;
            case "listo":
                titulo = "¡Pedido #" + folio + " LISTO!";
                mensaje = cliente + " • Pasa a recoger tus alimentos en caja";
                progreso = 90;
                enCurso = true;
                colorAcento = Color.parseColor("#16A34A");
                break;
            case "entregado":
                titulo = "Pedido #" + folio + " Entregado";
                mensaje = cliente + " • ¡Gracias por tu compra! Buen provecho";
                progreso = 100;
                enCurso = false;
                colorAcento = Color.parseColor("#0D9488");
                break;
            default:
                titulo = "Pedido #" + folio + " Recibido";
                mensaje = cliente + " • Tu orden entró a la fila de cocina";
                progreso = 30;
                enCurso = true;
                colorAcento = Color.parseColor("#FF6600");
                break;
        }

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_fasteat_logo)
                .setContentTitle(titulo)
                .setContentText(mensaje)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(mensaje))
                .setColor(colorAcento)
                .setColorized(true)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_STATUS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(enCurso)
                .setAutoCancel(!enCurso)
                .setOnlyAlertOnce(false)
                .setContentIntent(pendingIntent);

        if (enCurso) {
            builder.setProgress(100, progreso, false);
        } else {
            builder.setProgress(0, 0, false);
        }

        manager.notify(notifId, builder.build());
    }

    public static void mostrarNotificacionLocal(Context context, String titulo, String mensaje) {
        NotificationManager manager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (manager == null) return;
        asegurarCanal(manager);

        Intent intent = new Intent(context, MenuActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_fasteat_logo)
                .setContentTitle(titulo)
                .setContentText(mensaje)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        manager.notify((int) System.currentTimeMillis(), builder.build());
    }
}