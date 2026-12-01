package com.deividnn.feedreader.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.deividnn.feedreader.entity.FeedItem;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Testes unitários para o serviço de leitura de feeds {@link FeedReaderService}.
 */
class FeedReaderServiceTest {

    /** Instância do serviço sob teste. */
    private final FeedReaderService service = new FeedReaderService();

    /**
     * Valida a leitura e conversão de um documento RSS 2.0 servido localmente via HTTP.
     */
    @Test
    void deveLerEConverterFeedRssValido() throws IOException {
        // Documento RSS 2.0 de exemplo com um item completo
        String rssXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <rss version="2.0">
                  <channel>
                    <title>Canal Teste</title>
                    <link>http://localhost/canal</link>
                    <description>Feed de teste</description>
                    <item>
                      <title>Notícia Java 25</title>
                      <description>Lançamento LTS com recursos modernos.</description>
                      <link>https://example.com/java-25</link>
                      <pubDate>Tue, 01 Dec 2026 10:00:00 +0000</pubDate>
                    </item>
                  </channel>
                </rss>
                """;

        // Sobe servidor HTTP local em porta aleatória para evitar dependência de internet
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/rss.xml", exchange -> {
            byte[] payload = rssXml.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/rss+xml; charset=UTF-8");
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });
        server.start();

        try {
            // Constrói URL apontando para o servidor HTTP local
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/rss.xml";
            List<FeedItem> itens = service.lerFeed(url);

            // Valida os campos extraídos do item RSS
            assertEquals(1, itens.size());
            FeedItem item = itens.get(0);
            assertEquals("Notícia Java 25", item.titulo());
            assertEquals("Lançamento LTS com recursos modernos.", item.descricao());
            assertEquals("https://example.com/java-25", item.link());
            assertTrue(item.dataPublicacao().contains("01/12/2026"));
        } finally {
            server.stop(0);
        }
    }

    /**
     * Garante rejeição imediata quando a URL informada for nula ou em branco.
     */
    @Test
    void deveLancarExcecaoQuandoUrlForVazia() {
        assertThrows(IllegalArgumentException.class, () -> service.lerFeed("   "));
        assertThrows(IllegalArgumentException.class, () -> service.lerFeed(null));
    }
}
