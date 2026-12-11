package com.termux.app.orquestrador;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * Validação da mensagem de dados do FCM. Nenhum campo vira comando: o {@code id} só
 * aceita {@code [A-Za-z0-9][A-Za-z0-9_-]{0,63}} (nunca começa com "-", não vira opção), a {@code acao} sai de uma lista fechada e
 * título/texto são só exibidos (sem caracteres de controle, com tamanho limitado).
 * Java puro, sem Android, para ser testado em unidade.
 */
public final class PayloadOrquestrador {

    public static final Pattern ID_VALIDO = Pattern.compile("[A-Za-z0-9][A-Za-z0-9_-]{0,63}");
    /** Ações aceitas. Cada uma vira um argumento fixo do script da home. */
    public static final String ACAO_ABRIR = "abrir";

    static final int MAX_TITULO = 120;
    static final int MAX_TEXTO = 240;

    public final String id;
    public final String acao;
    public final String titulo;
    public final String texto;

    private PayloadOrquestrador(String id, String acao, String titulo, String texto) {
        this.id = id;
        this.acao = acao;
        this.titulo = titulo;
        this.texto = texto;
    }

    /** Devolve a mensagem validada ou {@code null} se ela deve ser ignorada. */
    public static PayloadOrquestrador de(Map<String, String> dados) {
        if (dados == null) return null;
        String id = dados.get("id");
        String acao = dados.get("acao");
        if (!idValido(id) || !acaoValida(acao)) return null;
        String titulo = limpar(dados.get("titulo"), MAX_TITULO);
        if (titulo.isEmpty()) titulo = "Orquestrador";
        return new PayloadOrquestrador(id, acao, titulo, limpar(dados.get("texto"), MAX_TEXTO));
    }

    public static boolean idValido(String id) {
        return id != null && ID_VALIDO.matcher(id).matches();
    }

    public static boolean acaoValida(String acao) {
        return ACAO_ABRIR.equals(acao);
    }

    /** Texto exibível: sem controle/quebras, espaços normalizados, cortado com reticências. */
    static String limpar(String s, int max) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        boolean espaco = false;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            boolean controle = Character.isISOControl(cp) || Character.getType(cp) == Character.FORMAT;
            if (controle || Character.isWhitespace(cp)) {
                espaco = b.length() > 0;
                continue;
            }
            if (espaco) b.append(' ');
            espaco = false;
            b.appendCodePoint(cp);
        }
        String r = b.toString();
        if (r.codePointCount(0, r.length()) > max) {
            r = r.substring(0, r.offsetByCodePoints(0, max - 1)) + "…";
        }
        return r;
    }
}
