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
 * Resultado (1 mostrou; 2 aba não existe; 3 serviço indisponível) vai no código do broadcast e
 * no arquivo {@code mostrar-aba} ("<resultado> <pid>"), porque o {@code am} do Termux no
 * Android 14+ não espera o resultado. Um APK sem este receiver não grava nada, e o script
 * segue sem a ação.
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
            responder(2, pid);
            return;
        }
        IBinder binder = peekService(context, new Intent(context, TermuxService.class));
        if (!(binder instanceof TermuxService.LocalBinder)) {
            Logger.logWarn(Orquestrador.LOG_TAG, "MOSTRAR_ABA: serviço indisponível");
            responder(3, pid);
            return;
        }
        boolean mostrou = ((TermuxService.LocalBinder) binder).service.mostrarSessaoDoPid(pid);
        Logger.logInfo(Orquestrador.LOG_TAG, "MOSTRAR_ABA pid " + pid + (mostrou ? ": mostrada" : ": não existe"));
        responder(mostrou ? 1 : 2, pid);
    }

    private void responder(int resultado, int pid) {
        setResultCode(resultado);
        Orquestrador.gravar(Orquestrador.ARQ_MOSTRAR_ABA, resultado + " " + pid + "\n", false);
    }
}
