package com.deividnn.feedreader.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.deividnn.feedreader.entity.Feed;
import com.deividnn.feedreader.util.hibernate.HibernateSF;
import java.util.List;
import org.hibernate.Session;
import org.hibernate.query.Query;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Testes unitários para as operações de persistência do {@link FeedDAO}.
 */
@ExtendWith(MockitoExtension.class)
class FeedDAOTest {

    /** Mock do gerenciador de sessão Hibernate. */
    @Mock
    private HibernateSF hibernateSF;

    /** Mock da sessão ativa do Hibernate. */
    @Mock
    private Session session;

    /** Mock de consulta tipada do Hibernate. */
    @Mock
    private Query<Feed> query;

    /** Instância do DAO sob teste. */
    private FeedDAO feedDAO;

    /**
     * Inicializa o DAO e configura o retorno padrão da sessão antes de cada teste.
     */
    @BeforeEach
    void setUp() {
        when(hibernateSF.getCurrentSession()).thenReturn(session);
        feedDAO = new FeedDAO(hibernateSF);
    }

    /**
     * Garante que inserir delega para {@code Session.persist}.
     */
    @Test
    void deveInserirFeedComPersist() {
        Feed feed = new Feed();
        feedDAO.inserir(feed);
        verify(session).persist(feed);
    }

    /**
     * Garante que atualizar delega para {@code Session.merge} e retorna a instância gerenciada.
     */
    @Test
    void deveAtualizarFeedComMerge() {
        Feed entrada = new Feed();
        Feed gerenciado = new Feed();
        when(session.merge(entrada)).thenReturn(gerenciado);

        Feed resultado = feedDAO.atualizar(entrada);

        assertSame(gerenciado, resultado);
        verify(session).merge(entrada);
    }

    /**
     * Garante que excluir remove diretamente quando a entidade já está gerenciada na sessão.
     */
    @Test
    void deveExcluirFeedGerenciadoDiretamente() {
        Feed feed = new Feed();
        when(session.contains(feed)).thenReturn(true);

        feedDAO.excluir(feed);

        verify(session).remove(feed);
    }

    /**
     * Garante que excluir reanexa via merge antes de remover quando a entidade está destacada.
     */
    @Test
    void deveReanexarEExcluirFeedDestacado() {
        Feed destacado = new Feed();
        Feed gerenciado = new Feed();
        when(session.contains(destacado)).thenReturn(false);
        when(session.merge(destacado)).thenReturn(gerenciado);

        feedDAO.excluir(destacado);

        verify(session).merge(destacado);
        verify(session).remove(gerenciado);
    }

    /**
     * Garante que pegar busca pelo identificador {@link Long} na sessão Hibernate.
     */
    @Test
    void deveBuscarFeedPorIdLong() {
        Feed esperado = new Feed();
        esperado.setId(10L);
        when(session.get(Feed.class, 10L)).thenReturn(esperado);

        Feed resultado = feedDAO.pegar(10L);

        assertSame(esperado, resultado);
    }

    /**
     * Garante que listar executa a consulta HQL tipada ordenada por ID decrescente.
     */
    @Test
    void deveListarFeedsOrdenadosPorIdDecrescente() {
        List<Feed> esperados = List.of(new Feed(), new Feed());
        when(session.createQuery("select f from Feed f order by f.id desc", Feed.class)).thenReturn(query);
        when(query.getResultList()).thenReturn(esperados);

        List<Feed> resultado = feedDAO.listar();

        assertEquals(2, resultado.size());
        assertSame(esperados, resultado);
    }
}
