package com.deividnn.feedreader.dao;

import com.deividnn.feedreader.entity.Feed;
import com.deividnn.feedreader.util.hibernate.HibernateSF;
import com.deividnn.feedreader.util.hibernate.Transactional;
import jakarta.inject.Inject;
import java.io.Serializable;
import java.util.List;
import org.hibernate.Session;

/**
 * Objeto de acesso a dados (DAO) responsável pelas operações CRUD da entidade {@link Feed}.
 */
public class FeedDAO implements Serializable {

    /** Versão de serialização para compatibilidade com beans de escopo de visão. */
    private static final long serialVersionUID = 1L;

    /** Provedor da sessão Hibernate da requisição atual injetado via CDI. */
    @Inject
    private HibernateSF sessionFactory;

    /**
     * Construtor padrão sem argumentos exigido pelo CDI.
     */
    public FeedDAO() {
    }

    /**
     * Construtor auxiliar para injeção direta em testes unitários.
     *
     * @param sessionFactory provedor de sessão Hibernate
     */
    public FeedDAO(HibernateSF sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    /**
     * Persiste um novo registro de feed no banco de dados.
     *
     * @param feed entidade {@link Feed} a ser inserida
     */
    @Transactional
    public void inserir(Feed feed) {
        sessionFactory.getCurrentSession().persist(feed);
    }

    /**
     * Atualiza um registro existente de feed no banco de dados.
     *
     * @param feed entidade {@link Feed} com os dados atualizados
     * @return instância gerenciada após o merge
     */
    @Transactional
    public Feed atualizar(Feed feed) {
        return sessionFactory.getCurrentSession().merge(feed);
    }

    /**
     * Remove um registro de feed do banco de dados, reanexando-o caso esteja destacado (detached).
     *
     * @param feed entidade {@link Feed} a ser removida
     */
    @Transactional
    public void excluir(Feed feed) {
        // Obtém a sessão atual para verificar se a entidade está gerenciada
        Session session = sessionFactory.getCurrentSession();
        // Reanexa a entidade via merge caso pertença a uma requisição anterior
        Feed gerenciado = session.contains(feed) ? feed : session.merge(feed);
        // Remove efetivamente o registro da base
        session.remove(gerenciado);
    }

    /**
     * Busca um feed pelo seu identificador único.
     *
     * @param id identificador do feed
     * @return instância encontrada ou {@code null} se inexistente
     */
    public Feed pegar(Long id) {
        return sessionFactory.getCurrentSession().get(Feed.class, id);
    }

    /**
     * Lista todos os feeds cadastrados ordenados do mais recente (maior ID) para o mais antigo.
     *
     * @return lista ordenada de feeds
     */
    public List<Feed> listar() {
        return sessionFactory.getCurrentSession()
                .createQuery("select f from Feed f order by f.id desc", Feed.class)
                .getResultList();
    }
}
