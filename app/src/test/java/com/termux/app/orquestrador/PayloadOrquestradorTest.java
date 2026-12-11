package com.termux.app.orquestrador;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

/** Teste de segurança: payload inválido é ignorado e nenhum campo vira comando. */
public class PayloadOrquestradorTest {

    private static Map<String, String> dados(String id, String acao, String titulo, String texto) {
        Map<String, String> m = new HashMap<>();
        if (id != null) m.put("id", id);
        if (acao != null) m.put("acao", acao);
        if (titulo != null) m.put("titulo", titulo);
        if (texto != null) m.put("texto", texto);
        return m;
    }

    @Test
    public void aceitaPayloadValido() {
        PayloadOrquestrador p = PayloadOrquestrador.de(
            dados("sessao-pc-trabalho-2612111200-abcd1234", "abrir", "PC: sessão terminou", "Sessão “x” terminou."));
        assertNotNull(p);
        assertEquals("sessao-pc-trabalho-2612111200-abcd1234", p.id);
        assertEquals("abrir", p.acao);
        assertEquals("PC: sessão terminou", p.titulo);
    }

    @Test
    public void ignoraIdInvalido() {
        String[] ruins = {null, "", "a b", "../../etc/passwd", "a;rm -rf ~", "$(id)", "`id`", "a\nb",
            "ação", "x'y", "x\"y", "a/b", "-", "a|b", "-x", "--help", new String(new char[65]).replace('\0', 'a')};
        for (String id : ruins) {
            assertNull("id aceito: " + id, PayloadOrquestrador.de(dados(id, "abrir", "t", "x")));
        }
        assertNotNull(PayloadOrquestrador.de(dados(new String(new char[64]).replace('\0', 'a'), "abrir", "t", "x")));
    }

    @Test
    public void ignoraAcaoForaDaLista() {
        String[] ruins = {null, "", "ABRIR", "abrir ", "executar", "abrir;id", "sh", "rm", "abrir\n"};
        for (String acao : ruins) {
            assertNull("ação aceita: " + acao, PayloadOrquestrador.de(dados("a1", acao, "t", "x")));
        }
    }

    @Test
    public void textoSoParaExibir() {
        PayloadOrquestrador p = PayloadOrquestrador.de(
            dados("a1", "abrir", "linha1\nlinha2\u0000‮", "  muito\t\r\n espaço  "));
        assertNotNull(p);
        assertEquals("linha1 linha2", p.titulo);
        assertEquals("muito espaço", p.texto);
        StringBuilder longo = new StringBuilder();
        for (int i = 0; i < 500; i++) longo.append('é');
        p = PayloadOrquestrador.de(dados("a1", "abrir", null, longo.toString()));
        assertEquals("Orquestrador", p.titulo);
        assertEquals(PayloadOrquestrador.MAX_TEXTO, p.texto.codePointCount(0, p.texto.length()));
    }

    @Test
    public void ignoraMapaNulo() {
        assertNull(PayloadOrquestrador.de(null));
    }
}
