package com.termux.app.orquestrador;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.IBinder;

import com.termux.app.TermuxService;
import com.termux.shared.logger.Logger;

/**
 * Patch do fork: "mostrar a aba do PC". O script {@code ~/.termux/orquestrador/acao} pede
 * {@code am broadcast -a com.termux.orquestrador.MOSTRAR_ABA -n com.termux/.app.orquestrador.OrquestradorAbaReceiver --ei pid <pid>}
 * e o Termux traz para a frente a aba cujo processo tem esse pid. Receiver não exportado: só
 * o próprio app (o {@code am} roda com o uid do Termux) chega aqui.
 * Resultado do broadcast: 1 mostrou; 2 aba não existe; 3 serviço indisponível. Um APK sem
 * este receiver responde 0, e o script segue sem a ação.
 */
public class OrquestradorAbaReceiver extends BroadcastReceiver {

    static final String MOSTRAR_ABA = "com.termux.orquestrador.MOSTRAR_ABA";
    private static final String EXTRA_PID = "pid";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!MOSTRAR_ABA.equals(intent.getAction())) return;
        int pid = intent.getIntExtra(EXTRA_PID, -1);
        if (pid <= 0) {
            Logger.logWarn(Orquestrador.LOG_TAG, "MOSTRAR_ABA ignorado: pid inválido");
            setResultCode(2);
            return;
        }
        IBinder binder = peekService(context, new Intent(context, TermuxService.class));
        if (!(binder instanceof TermuxService.LocalBinder)) {
            Logger.logWarn(Orquestrador.LOG_TAG, "MOSTRAR_ABA: serviço indisponível");
            setResultCode(3);
            return;
        }
        boolean mostrou = ((TermuxService.LocalBinder) binder).service.mostrarSessaoDoPid(pid);
        Logger.logInfo(Orquestrador.LOG_TAG, "MOSTRAR_ABA pid " + pid + (mostrou ? ": mostrada" : ": não existe"));
        setResultCode(mostrou ? 1 : 2);
    }
}
