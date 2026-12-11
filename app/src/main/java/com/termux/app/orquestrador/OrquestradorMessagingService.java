package com.termux.app.orquestrador;

import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.annotation.NonNull;

import com.google.firebase.messaging.FirebaseMessagingService;
import com.google.firebase.messaging.RemoteMessage;
import com.termux.R;
import com.termux.shared.logger.Logger;

/** Recebe as mensagens de dados do servidor e mostra a notificação nativa. */
public class OrquestradorMessagingService extends FirebaseMessagingService {

    @Override
    public void onNewToken(@NonNull String token) {
        Orquestrador.gravarToken(token);
    }

    @Override
    public void onMessageReceived(@NonNull RemoteMessage mensagem) {
        PayloadOrquestrador p = PayloadOrquestrador.de(mensagem.getData());
        if (p == null) {
            // Nada do payload é registrado além do tamanho: pode ser lixo ou tentativa de injeção.
            Logger.logWarn(Orquestrador.LOG_TAG, "Mensagem FCM ignorada (id ou ação inválidos), campos: "
                + mensagem.getData().size());
            return;
        }
        Orquestrador.registrarRecebido(p.id);
        mostrar(this, p);
    }

    static void mostrar(Context context, PayloadOrquestrador p) {
        Orquestrador.criarCanal(context);
        int nid = Orquestrador.idNotificacao(p.id);
        Notification.Builder b = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? new Notification.Builder(context, Orquestrador.CANAL)
            : new Notification.Builder(context);
        PendingIntent abrir = OrquestradorReceiver.intent(context, OrquestradorReceiver.ABRIR, p.id, nid);
        b.setSmallIcon(R.drawable.ic_service_notification)
            .setContentTitle(p.titulo)
            .setContentText(p.texto)
            .setStyle(new Notification.BigTextStyle().bigText(p.texto))
            .setAutoCancel(true)
            .setContentIntent(abrir)
            .addAction(new Notification.Action.Builder(null, "Abrir", abrir).build())
            .addAction(new Notification.Action.Builder(null, "Dispensar",
                OrquestradorReceiver.intent(context, OrquestradorReceiver.DISPENSAR, p.id, nid)).build());
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) b.setPriority(Notification.PRIORITY_HIGH);
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.notify(nid, b.build());
    }
}
