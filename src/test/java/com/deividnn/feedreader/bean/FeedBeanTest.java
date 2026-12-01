package com.deividnn.feedreader.bean;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deividnn.feedreader.dao.FeedDAO;
import com.deividnn.feedreader.entity.Feed;
import com.deividnn.feedreader.entity.FeedItem;
import com.deividnn.feedreader.service.FeedReaderService;
import java.io.IOException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Testes unitários para as regras de interface e controle de estado do {@link FeedBean}.
 */
@ExtendWith(MockitoExtension.class)
class FeedBeanTest {

    /** Mock do DAO de feeds. */
    @Mock
    private FeedDAO feedDAO;

    /** Mock do serviço de leitura de feeds RSS. */
    @Mock
    private FeedReaderService feedReaderService;

    /** Bean sob teste. */
    private FeedBean feedBean;

    /**
     * Instancia o bean com os mocks antes de cada teste.
     */
    @BeforeEach
    void setUp() {
        feedBean = new FeedBean(feedDAO, feedReaderService);
    }

    /**
     * Valida o estado inicial e o carregamento da listagem no método {@code init()}.
     */
    @Test
    void deveInicializarEstadoECarregarFeeds() {
        Feed f = new Feed();
        f.setId(1L);
        when(feedDAO.listar()).thenReturn(List.of(f));

        feedBean.init();

        assertFalse(feedBean.isEdicao());
        assertFalse(feedBean.isVerfeed());
        assertEquals(1, feedBean.getFeeds().size());
    }

    /**
     * Valida inserção de novo feed normalizando descrição em maiúsculas e preenchendo data/hora.
     */
    @Test
    void deveInserirNovoFeedNormalizado() {
        when(feedDAO.listar()).thenReturn(List.of());
        feedBean.editar();
        feedBean.getFeed().setDescricao("  blog java  ");
        feedBean.getFeed().setUrl(" https://example.com/rss ");

        feedBean.salvar();

        verify(feedDAO).inserir(any(Feed.class));
        assertEquals("BLOG JAVA", feedBean.getFeed().getDescricao());
        assertEquals("https://example.com/rss", feedBean.getFeed().getUrl());
        assertNotNull(feedBean.getFeed().getDatahora());
        assertFalse(feedBean.isEdicao());
    }

    /**
     * Valida atualização de feed existente quando o ID já está preenchido.
     */
    @Test
    void deveAtualizarFeedExistente() {
        Feed existente = new Feed();
        existente.setId(5L);
        existente.setDescricao("antigo");
        existente.setUrl("https://example.com/feed");
        when(feedDAO.listar()).thenReturn(List.of(existente));

        feedBean.editar(existente);
        feedBean.salvar();

        verify(feedDAO).atualizar(existente);
        assertEquals("ANTIGO", existente.getDescricao());
        assertFalse(feedBean.isEdicao());
    }

    /**
     * Valida exclusão de feed e recarregamento da lista.
     */
    @Test
    void deveExcluirFeedERecarregarLista() {
        Feed alvo = new Feed();
        alvo.setId(3L);
        alvo.setDescricao("FEED REMOVER");
        when(feedDAO.listar()).thenReturn(List.of());

        feedBean.excluir(alvo);

        verify(feedDAO).excluir(alvo);
        assertTrue(feedBean.getFeeds().isEmpty());
    }

    /**
     * Valida carregamento dos itens RSS ao acionar o modo de visualização.
     */
    @Test
    void deveCarregarItensAoVisualizarFeed() throws IOException {
        Feed alvo = new Feed();
        alvo.setDescricao("RSS TESTE");
        alvo.setUrl("https://example.com/rss");
        FeedItem item = new FeedItem("Título", "Resumo", "01/12/2026 10:00:00", "https://example.com/post");
        when(feedReaderService.lerFeed("https://example.com/rss")).thenReturn(List.of(item));

        feedBean.ver(alvo);

        assertTrue(feedBean.isVerfeed());
        assertFalse(feedBean.isEdicao());
        assertEquals(1, feedBean.getItensFeed().size());
        assertEquals("Título", feedBean.getItensFeed().get(0).titulo());
    }

    /**
     * Garante tratamento seguro quando a leitura do feed RSS falha com erro de rede.
     */
    @Test
    void deveTratarErroAoVisualizarFeedInacessivel() throws IOException {
        Feed alvo = new Feed();
        alvo.setDescricao("RSS FALHA");
        alvo.setUrl("https://invalido.local/rss");
        doThrow(new IOException("Conexão recusada")).when(feedReaderService).lerFeed(alvo.getUrl());

        feedBean.ver(alvo);

        assertTrue(feedBean.isVerfeed());
        assertTrue(feedBean.getItensFeed().isEmpty());
    }

    /**
     * Valida que cancelar limpa flags de edição/visualização e os itens carregados.
     */
    @Test
    void deveResetarEstadoAoCancelar() {
        feedBean.editar();
        feedBean.cancelar();

        assertFalse(feedBean.isEdicao());
        assertFalse(feedBean.isVerfeed());
        assertTrue(feedBean.getItensFeed().isEmpty());
    }
}
