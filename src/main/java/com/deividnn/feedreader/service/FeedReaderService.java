package com.deividnn.feedreader.service;

import com.apptasticsoftware.rssreader.Item;
import com.apptasticsoftware.rssreader.RssReader;
import com.deividnn.feedreader.entity.FeedItem;
import jakarta.enterprise.context.ApplicationScoped;
import java.io.IOException;
import java.io.Serializable;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Serviço responsável por consultar e converter entradas de feeds RSS/Atom em objetos {@link FeedItem}.
 */
@ApplicationScoped
public class FeedReaderService implements Serializable {

    /** Versão de serialização para compatibilidade com injeção em beans de escopo de visão. */
    private static final long serialVersionUID = 1L;

    /** Formato brasileiro de data e hora aplicado na exibição da publicação do feed. */
    private static final DateTimeFormatter FORMATO_DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    /**
     * Lê a URL informada e retorna a lista de itens publicados no feed RSS ou Atom.
     *
     * @param url endereço HTTP/HTTPS do feed RSS ou Atom
     * @return lista imutável de {@link FeedItem} extraídos da origem
     * @throws IOException caso ocorra falha de rede ou leitura do documento XML
     */
    public List<FeedItem> lerFeed(String url) throws IOException {
        // Rejeita URL nula ou vazia antes de tentar acesso de rede
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("A URL do feed não pode ser vazia.");
        }
        // Instancia o leitor RSS moderno compatível com RSS 2.0 e Atom
        RssReader reader = new RssReader();
        // Lê o fluxo de itens e converte cada entrada em um FeedItem pronto para a camada de visualização
        return reader.read(url)
                .map(this::converterItem)
                .toList();
    }

    /**
     * Converte um {@link Item} da biblioteca RssReader em um registro {@link FeedItem} com valores seguros.
     *
     * @param item item bruto lido do documento RSS/Atom
     * @return registro {@link FeedItem} com textos e data formatada
     */
    FeedItem converterItem(Item item) {
        // Extrai título com texto padrão caso ausente no XML
        String titulo = item.getTitle().orElse("Sem título");
        // Extrai descrição priorizando description e recorrendo a content
        String descricao = item.getDescription()
                .or(item::getContent)
                .orElse("");
        // Formata a data de publicação ZonedDateTime quando disponível, ou usa o texto bruto
        String dataPublicacao = item.getPubDateAsZonedDateTime()
                .map(this::formatarData)
                .orElseGet(() -> item.getPubDate().orElse(""));
        // Extrai o link da publicação ou vazio se ausente
        String link = item.getLink().orElse("");
        return new FeedItem(titulo, descricao, dataPublicacao, link);
    }

    /**
     * Formata uma data com fuso horário no padrão {@code dd/MM/yyyy HH:mm:ss}.
     *
     * @param data data/hora com fuso horário
     * @return data/hora formatada em texto
     */
    private String formatarData(ZonedDateTime data) {
        return FORMATO_DATA.format(data);
    }
}
