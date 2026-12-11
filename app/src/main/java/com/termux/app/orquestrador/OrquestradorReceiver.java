package com.termux.app.orquestrador;

import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import com.termux.app.TermuxService;
import com.termux.shared.logger.Logger;
import com.termux.shared.net.uri.UriUtils;
import com.termux.shared.shell.command.ExecutionCommand;
import com.termux.shared.termux.TermuxConstants.TERMUX_APP.TERMUX_SERVICE;

import java.io.File;

/**
 * Botões da notificação (receiver não exportado: só as PendingIntents do próprio app chegam).
 * "Abrir" roda numa aba nova o script fixo {@code ~/.termux/orquestrador/acao abrir <id>};
 * o id é validado de novo aqui.
 */
public class OrquestradorReceiver extends BroadcastReceiver {

    static final String ABRIR = "com.termux.orquestrador.ABRIR";
    static final String DISPENSAR = "com.termux.orquestrador.DISPENSAR";
    private static final String EXTRA_ID = "id";
    private static final String EXTRA_NID = "nid";

    static PendingIntent intent(Context context, String acao, String id, int nid) {
        Intent i = new Intent(context, OrquestradorReceiver.class).setAction(acao)
            .putExtra(EXTRA_ID, id).putExtra(EXTRA_NID, nid);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) flags |= PendingIntent.FLAG_IMMUTABLE;
        int req = nid ^ (ABRIR.equals(acao) ? 1 : 2);
        return PendingIntent.getBroadcast(context, req, i, flags);
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        String id = intent.getStringExtra(EXTRA_ID);
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(intent.getIntExtra(EXTRA_NID, 0));
        if (!ABRIR.equals(intent.getAction())) return;
        if (!PayloadOrquestrador.idValido(id)) {
            Logger.logWarn(Orquestrador.LOG_TAG, "Abrir ignorado: id inválido");
            return;
        }
        File script = new File(Orquestrador.SCRIPT_ACAO);
        if (!script.isFile() || !script.canExecute()) {
            Logger.logError(Orquestrador.LOG_TAG, "Script ausente ou não executável: " + Orquestrador.SCRIPT_ACAO);
            return;
        }
        Intent exec = new Intent(TERMUX_SERVICE.ACTION_SERVICE_EXECUTE, UriUtils.getFileUri(Orquestrador.SCRIPT_ACAO));
        exec.setClass(context, TermuxService.class);
        exec.putExtra(TERMUX_SERVICE.EXTRA_ARGUMENTS, new String[]{PayloadOrquestrador.ACAO_ABRIR, id});
        exec.putExtra(TERMUX_SERVICE.EXTRA_RUNNER, ExecutionCommand.Runner.TERMINAL_SESSION.getName());
        exec.putExtra(TERMUX_SERVICE.EXTRA_SESSION_ACTION,
            String.valueOf(TERMUX_SERVICE.VALUE_EXTRA_SESSION_ACTION_SWITCH_TO_NEW_SESSION_AND_OPEN_ACTIVITY));
        exec.putExtra(TERMUX_SERVICE.EXTRA_COMMAND_LABEL, "orquestrador " + id);
        Logger.logInfo(Orquestrador.LOG_TAG, "Abrindo aviso " + id);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(exec);
        else context.startService(exec);
    }
}
