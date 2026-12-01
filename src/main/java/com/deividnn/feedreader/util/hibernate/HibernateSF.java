package com.deividnn.feedreader.util.hibernate;

import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import org.hibernate.Session;
import org.hibernate.SessionFactory;

/**
 * Bean de escopo de requisição que gerencia o ciclo de vida da {@link Session} do Hibernate por requisição HTTP.
 */
@RequestScoped
public class HibernateSF {

    /** Fábrica de sessões do Hibernate injetada pelo container CDI. */
    @Inject
    private SessionFactory sessionFactory;

    /** Sessão Hibernate atualmente aberta para a requisição em andamento. */
    private Session currentSession;

    /**
     * Construtor padrão sem argumentos utilizado pelo proxy CDI.
     */
    public HibernateSF() {
    }

    /**
     * Construtor auxiliar para injeção direta em testes unitários.
     *
     * @param sessionFactory fábrica de sessões a ser utilizada
     */
    HibernateSF(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    /**
     * Retorna a sessão Hibernate ativa da requisição atual, abrindo uma nova se necessário.
     *
     * @return sessão Hibernate aberta
     */
    public Session getCurrentSession() {
        // Abre uma nova sessão caso ainda não exista ou tenha sido fechada
        if (currentSession == null || !currentSession.isOpen()) {
            currentSession = sessionFactory.openSession();
        }
        return currentSession;
    }

    /**
     * Fecha a sessão Hibernate automaticamente ao final da requisição HTTP.
     */
    @PreDestroy
    void closeSession() {
        // Garante fechamento seguro evitando vazamento de conexões do pool
        if (currentSession != null && currentSession.isOpen()) {
            currentSession.close();
        }
    }
}
