package com.deividnn.feedreader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpServer;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.catalina.Context;
import org.apache.catalina.startup.Tomcat;
import org.apache.tomcat.util.scan.StandardJarScanner;
import org.htmlunit.NicelyResynchronizingAjaxController;
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlButton;
import org.htmlunit.html.HtmlInput;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Teste integrado ponta a ponta (E2E) que sobe o WAR real no Apache Tomcat 11 embarcado com banco H2 em memória
 * e valida o fluxo completo de listagem, inserção, leitura de feed RSS e exclusão via HtmlUnit.
 */
class FeedReaderE2EIT {

    /** Instância do servidor Apache Tomcat 11 embarcado. */
    private static Tomcat tomcat;

    /** Diretório temporário de trabalho do Tomcat embarcado. */
    private static Path tomcatBaseDir;

    /** Servidor HTTP local que serve um feed RSS 2.0 controlado para o teste E2E. */
    private static HttpServer rssServer;

    /** URL base da aplicação em execução no Tomcat embarcado. */
    private static String baseUrl;

    /** URL do feed RSS local servido durante o teste. */
    private static String localRssUrl;

    /**
     * Inicializa banco H2 em memória, servidor RSS local e Tomcat 11 embarcado com o WAR empacotado.
     */
    @BeforeAll
    static void startServer() throws Exception {
        // Configura propriedades de sistema para o Hibernate usar H2 em memória durante o teste integrado
        System.setProperty("DB_DRIVER", "org.h2.Driver");
        System.setProperty("DB_URL", "jdbc:h2:mem:feedreader_it;MODE=PostgreSQL;DB_CLOSE_DELAY=-1");
        System.setProperty("DB_USER", "sa");
        System.setProperty("DB_PASSWORD", "");
        System.setProperty("HIBERNATE_HBM2DDL", "create-drop");
        System.setProperty("HIBERNATE_SHOW_SQL", "false");

        // Inicia servidor HTTP local fornecendo um documento RSS 2.0 válido
        startLocalRssServer();

        // Localiza o artefato WAR gerado pelo maven-war-plugin
        String warPathProp = System.getProperty("app.war.path", "target/feedreader-jsf.war");
        File warFile = new File(warPathProp).getAbsoluteFile();
        assertTrue(warFile.exists(), "Arquivo WAR não encontrado em: " + warFile.getAbsolutePath());

        // Cria diretório base temporário e subdiretório webapps exigido para expansão do WAR pelo Tomcat
        tomcatBaseDir = Files.createTempDirectory("tomcat-feedreader-it");
        Files.createDirectories(tomcatBaseDir.resolve("webapps"));

        // Configura o Tomcat 11 em porta aleatória (0) com suporte a JNDI (necessário para BeanManager do Weld)
        tomcat = new Tomcat();
        tomcat.setBaseDir(tomcatBaseDir.toString());
        tomcat.setPort(0);
        tomcat.enableNaming();
        tomcat.getConnector();

        // Faz deploy do WAR no context path oficial /feedreader-jsf
        Context ctx = tomcat.addWebapp("/feedreader-jsf", warFile.getAbsolutePath());
        ctx.setReloadable(false);
        // Restringe a varredura de JARs ao conteúdo do WAR, evitando colisões com o classpath de testes
        StandardJarScanner jarScanner = new StandardJarScanner();
        jarScanner.setScanClassPath(false);
        jarScanner.setScanManifest(false);
        ctx.setJarScanner(jarScanner);

        // Inicia o servidor e resolve a porta efetivamente alocada
        tomcat.start();
        int port = tomcat.getConnector().getLocalPort();
        baseUrl = "http://127.0.0.1:" + port + "/feedreader-jsf";
    }

    /**
     * Sobe um servidor HTTP leve em localhost para fornecer um feed RSS determinístico nos testes.
     */
    private static void startLocalRssServer() throws IOException {
        String rssXml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <rss version="2.0">
                  <channel>
                    <title>Feed Local E2E</title>
                    <link>http://127.0.0.1/e2e</link>
                    <description>Canal de teste E2E</description>
                    <item>
                      <title>Artigo E2E Modernizado</title>
                      <description>Conteúdo validado ponta a ponta no Tomcat 11.</description>
                      <link>https://example.com/artigo-e2e</link>
                      <pubDate>Tue, 01 Dec 2026 12:00:00 +0000</pubDate>
                    </item>
                  </channel>
                </rss>
                """;
        rssServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        rssServer.createContext("/feed.xml", exchange -> {
            byte[] payload = rssXml.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/rss+xml; charset=UTF-8");
            exchange.sendResponseHeaders(200, payload.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(payload);
            }
        });
        rssServer.start();
        localRssUrl = "http://127.0.0.1:" + rssServer.getAddress().getPort() + "/feed.xml";
    }

    /**
     * Encerra o Tomcat embarcado, o servidor RSS local e limpa as propriedades de sistema.
     */
    @AfterAll
    static void stopServer() throws Exception {
        if (tomcat != null) {
            tomcat.stop();
            tomcat.destroy();
        }
        if (rssServer != null) {
            rssServer.stop(0);
        }
        System.clearProperty("DB_DRIVER");
        System.clearProperty("DB_URL");
        System.clearProperty("DB_USER");
        System.clearProperty("DB_PASSWORD");
        System.clearProperty("HIBERNATE_HBM2DDL");
        System.clearProperty("HIBERNATE_SHOW_SQL");
    }

    /**
     * Valida o fluxo completo da aplicação: carregamento inicial, cadastro de feed, leitura RSS e exclusão.
     */
    @Test
    void deveExecutarFluxoCompletoDeCrudELeituraDeFeed() throws Exception {
        // Configura HtmlUnit com JavaScript e sincronização automática de chamadas AJAX do PrimeFaces
        try (WebClient webClient = new WebClient()) {
            webClient.getOptions().setJavaScriptEnabled(true);
            webClient.getOptions().setCssEnabled(false);
            webClient.getOptions().setThrowExceptionOnScriptError(false);
            webClient.setAjaxController(new NicelyResynchronizingAjaxController());

            // 1. Carregamento inicial da página principal
            HtmlPage page = webClient.getPage(baseUrl + "/index.jsf");
            webClient.waitForBackgroundJavaScript(5000);
            assertEquals(200, page.getWebResponse().getStatusCode());
            assertEquals("Feeds RSS", page.getTitleText());
            assertTrue(page.asNormalizedText().contains("Nenhum feed cadastrado"));

            // 2. Abre o formulário de cadastro clicando em "Inserir"
            HtmlButton btnInserir = page.getHtmlElementById("form:btnInserir");
            page = btnInserir.click();
            webClient.waitForBackgroundJavaScript(5000);

            // 3. Preenche descrição e URL apontando para o servidor RSS local
            HtmlInput inputDesc = page.getHtmlElementById("form:desc");
            HtmlInput inputUrl = page.getHtmlElementById("form:url");
            inputDesc.setValue("Feed Teste E2E");
            inputUrl.setValue(localRssUrl);

            // 4. Clica em "Salvar" e confirma no diálogo global do PrimeFaces
            HtmlButton btnSalvar = page.getHtmlElementById("form:btnSalvar");
            page = btnSalvar.click();
            webClient.waitForBackgroundJavaScript(3000);

            HtmlButton btnConfirmarSim = page.getFirstByXPath("//button[contains(@class,'ui-confirmdialog-yes')]");
            page = btnConfirmarSim.click();
            webClient.waitForBackgroundJavaScript(5000);

            // Verifica que o feed foi salvo em maiúsculas e listado na tabela
            String textoAposSalvar = page.asNormalizedText();
            assertTrue(textoAposSalvar.contains("FEED TESTE E2E"));
            assertTrue(textoAposSalvar.contains(localRssUrl));

            // 5. Clica em "Ver" na linha do feed para validar a leitura do RSS local
            HtmlButton btnVer = page.getFirstByXPath("//button[.//span[text()='Ver']]");
            page = btnVer.click();
            webClient.waitForBackgroundJavaScript(5000);

            String textoLeitura = page.asNormalizedText();
            assertTrue(textoLeitura.contains("Artigo E2E Modernizado"));
            assertTrue(textoLeitura.contains("Conteúdo validado ponta a ponta no Tomcat 11."));

            // 6. Clica em "Voltar" para retornar à tabela de feeds
            HtmlButton btnVoltar = page.getHtmlElementById("form:btnVoltar");
            page = btnVoltar.click();
            webClient.waitForBackgroundJavaScript(5000);
            assertTrue(page.asNormalizedText().contains("FEED TESTE E2E"));

            // 7. Clica em "Excluir" e confirma no diálogo global
            HtmlButton btnExcluir = page.getFirstByXPath("//button[.//span[text()='Excluir']]");
            page = btnExcluir.click();
            webClient.waitForBackgroundJavaScript(3000);

            btnConfirmarSim = page.getFirstByXPath("//button[contains(@class,'ui-confirmdialog-yes')]");
            page = btnConfirmarSim.click();
            webClient.waitForBackgroundJavaScript(5000);

            // Verifica que o feed foi removido e a tabela voltou ao estado vazio
            String textoAposExcluir = page.asNormalizedText();
            assertFalse(textoAposExcluir.contains(localRssUrl));
            assertTrue(textoAposExcluir.contains("Nenhum feed cadastrado"));
        }
    }
}
