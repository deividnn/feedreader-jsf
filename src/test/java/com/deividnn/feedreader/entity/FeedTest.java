package com.deividnn.feedreader.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

/**
 * Testes unitários para a entidade {@link Feed}.
 */
class FeedTest {

    /**
     * Garante que getters, setters e representação textual funcionam conforme esperado.
     */
    @Test
    void deveArmazenarERecuperarAtributosCorretamente() {
        // Instancia a entidade e define todos os atributos
        LocalDateTime agora = LocalDateTime.of(2026, 12, 1, 10, 30, 0);
        Feed feed = new Feed();
        feed.setId(42L);
        feed.setDescricao("NOTICIAS JAVA");
        feed.setUrl("https://example.com/rss.xml");
        feed.setDatahora(agora);

        // Valida os valores retornados pelos getters
        assertEquals(42L, feed.getId());
        assertEquals("NOTICIAS JAVA", feed.getDescricao());
        assertEquals("https://example.com/rss.xml", feed.getUrl());
        assertEquals(agora, feed.getDatahora());
        assertTrue(feed.toString().contains("NOTICIAS JAVA"));
    }

    /**
     * Valida igualdade e hashCode baseados no identificador da entidade.
     */
    @Test
    void deveCompararIgualdadeEHashCodePorId() {
        // Cria dois feeds com o mesmo ID e um terceiro com ID diferente
        Feed f1 = new Feed();
        f1.setId(1L);
        Feed f2 = new Feed();
        f2.setId(1L);
        Feed f3 = new Feed();
        f3.setId(2L);

        // Verifica contratos reflexivo, simétrico e de desigualdade
        assertEquals(f1, f1);
        assertEquals(f1, f2);
        assertEquals(f1.hashCode(), f2.hashCode());
        assertNotEquals(f1, f3);
        assertNotEquals(f1, null);
        assertNotEquals(f1, "outro-tipo");
    }
}
