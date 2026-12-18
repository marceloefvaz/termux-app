package com.termux.app.orquestrador;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Context;
import android.os.Build;

import com.google.firebase.FirebaseApp;
import com.google.firebase.messaging.FirebaseMessaging;
import com.termux.shared.logger.Logger;
import com.termux.shared.termux.TermuxConstants;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Patch do fork: push do orquestrador pelo FCM. O Java fica mínimo e genérico; toda a
 * lógica mora nos scripts de {@code ~/.termux/orquestrador/}.
 */
public final class Orquestrador {

    static final String LOG_TAG = "Orquestrador";
    static final String CANAL = "orquestrador";
    public static final String DIR = TermuxConstants.TERMUX_HOME_DIR_PATH + "/.termux/orquestrador";
    /** Único executável que uma notificação pode disparar, sempre com argumentos validados. */
    public static final String SCRIPT_ACAO = DIR + "/acao";
    static final String ARQ_TOKEN = DIR + "/fcm-token";
    static final String ARQ_RECEBIDOS = DIR + "/recebidos";
    /** Resposta do MOSTRAR_ABA ("<resultado> <pid>"): o {@code am} do Termux no Android 14+ não espera o resultado do broadcast. */
    static final String ARQ_MOSTRAR_ABA = DIR + "/mostrar-aba";

    private Orquestrador() {}

    /** Chamado no onCreate do app: pede o token se o Firebase estiver configurado no build. */
    public static void iniciar(Context context) {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                Logger.logInfo(LOG_TAG, "Firebase não configurado neste build; push desligado");
                return;
            }
            FirebaseMessaging.getInstance().getToken().addOnSuccessListener(Orquestrador::gravarToken);
        } catch (Exception e) {
            Logger.logStackTraceWithMessage(LOG_TAG, "Falha ao iniciar o push", e);
        }
    }

    static synchronized void gravarToken(String token) {
        if (token == null || token.isEmpty()) return;
        if (gravar(ARQ_TOKEN, token + "\n", false))
            Logger.logInfo(LOG_TAG, "Token FCM gravado (" + token.length() + " caracteres)");
    }

    static synchronized void registrarRecebido(String id) {
        if (!PayloadOrquestrador.idValido(id)) return;
        gravar(ARQ_RECEBIDOS, System.currentTimeMillis() / 1000 + " " + id + "\n", true);
    }

    /** Grava com permissão 600 (só o app lê), dentro de {@link #DIR}. */
    static boolean gravar(String caminho, String conteudo, boolean acrescentar) {
        File arq = new File(caminho);
        File dir = arq.getParentFile();
        if (dir != null && !dir.isDirectory() && !dir.mkdirs()) {
            Logger.logError(LOG_TAG, "Não criou " + dir);
            return false;
        }
        File tmp = acrescentar ? arq : new File(caminho + ".tmp");
        try (FileOutputStream out = new FileOutputStream(tmp, acrescentar)) {
            out.write(conteudo.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            Logger.logStackTraceWithMessage(LOG_TAG, "Falha ao gravar " + caminho, e);
            return false;
        }
        //noinspection ResultOfMethodCallIgnored
        tmp.setReadable(false, false); tmp.setReadable(true, true);
        //noinspection ResultOfMethodCallIgnored
        tmp.setWritable(false, false); tmp.setWritable(true, true);
        return acrescentar || tmp.renameTo(arq);
    }

    static void criarCanal(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
        NotificationManager nm = context.getSystemService(NotificationManager.class);
        if (nm == null || nm.getNotificationChannel(CANAL) != null) return;
        NotificationChannel canal = new NotificationChannel(CANAL, "Orquestrador", NotificationManager.IMPORTANCE_HIGH);
        canal.setDescription("Avisos do orquestrador (servidor)");
        nm.createNotificationChannel(canal);
    }

    /** Id numérico estável da notificação para um aviso. */
    static int idNotificacao(String id) {
        return 0x4F520000 | (id.hashCode() & 0xFFFF);
    }
}
