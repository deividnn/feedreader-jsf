package com.deividnn.feedreader.util.hibernate;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Testes unitários para o gerenciamento de sessão do {@link HibernateSF}.
 */
@ExtendWith(MockitoExtension.class)
class HibernateSFTest {

    /** Mock da fábrica de sessões do Hibernate. */
    @Mock
    private SessionFactory sessionFactory;

    /** Mock da primeira sessão aberta. */
    @Mock
    private Session session;

    /** Instância sob teste. */
    private HibernateSF hibernateSF;

    /**
     * Instancia {@link HibernateSF} com o mock da fábrica de sessões.
     */
    @BeforeEach
    void setUp() {
        hibernateSF = new HibernateSF(sessionFactory);
    }

    /**
     * Garante abertura sob demanda e reutilização da sessão enquanto estiver aberta.
     */
    @Test
    void deveAbrirEReutilizarSessaoEnquantoAberta() {
        when(sessionFactory.openSession()).thenReturn(session);
        when(session.isOpen()).thenReturn(true);

        Session primeira = hibernateSF.getCurrentSession();
        Session segunda = hibernateSF.getCurrentSession();

        assertSame(session, primeira);
        assertSame(session, segunda);
        verify(sessionFactory, times(1)).openSession();
    }

    /**
     * Garante fechamento seguro da sessão aberta durante o encerramento da requisição.
     */
    @Test
    void deveFecharSessaoAbertaNoPreDestroy() {
        when(sessionFactory.openSession()).thenReturn(session);
        when(session.isOpen()).thenReturn(true);

        hibernateSF.getCurrentSession();
        hibernateSF.closeSession();

        verify(session).close();
    }

    /**
     * Garante que {@code closeSession} não falha quando nenhuma sessão foi aberta.
     */
    @Test
    void naoDeveFalharAoFecharSemSessaoAberta() {
        hibernateSF.closeSession();
        verify(session, never()).close();
    }
}
