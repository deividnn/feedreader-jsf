package com.deividnn.feedreader.util.hibernate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.interceptor.InvocationContext;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.resource.transaction.spi.TransactionStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Testes unitários para o interceptador transacional {@link TransactionManager}.
 */
@ExtendWith(MockitoExtension.class)
class TransactionManagerTest {

    /** Mock do gerenciador de sessão Hibernate. */
    @Mock
    private HibernateSF hibernateSF;

    /** Mock da sessão Hibernate. */
    @Mock
    private Session session;

    /** Mock da transação Hibernate. */
    @Mock
    private Transaction transaction;

    /** Mock do contexto de invocação CDI. */
    @Mock
    private InvocationContext invocationContext;

    /** Interceptador sob teste. */
    private TransactionManager transactionManager;

    /**
     * Configura o interceptador e o comportamento básico da sessão antes de cada teste.
     */
    @BeforeEach
    void setUp() {
        when(hibernateSF.getCurrentSession()).thenReturn(session);
        when(session.beginTransaction()).thenReturn(transaction);
        transactionManager = new TransactionManager(hibernateSF);
    }

    /**
     * Garante commit automático quando o método interceptado finaliza sem exceções.
     */
    @Test
    void deveFazerCommitQuandoExecucaoForBemSucedida() throws Exception {
        when(invocationContext.proceed()).thenReturn("ok");
        when(transaction.getStatus()).thenReturn(TransactionStatus.ACTIVE);

        Object resultado = transactionManager.handleTransaction(invocationContext);

        assertEquals("ok", resultado);
        verify(transaction).commit();
        verify(transaction, never()).rollback();
    }

    /**
     * Garante rollback e propagação da exceção quando o método interceptado falha.
     */
    @Test
    void deveFazerRollbackEPropagarExcecaoQuandoMetodoFalhar() throws Exception {
        when(invocationContext.proceed()).thenThrow(new IllegalStateException("falha de negócio"));
        when(transaction.getStatus()).thenReturn(TransactionStatus.ACTIVE);

        IllegalStateException erro = assertThrows(
                IllegalStateException.class,
                () -> transactionManager.handleTransaction(invocationContext)
        );

        assertEquals("falha de negócio", erro.getMessage());
        verify(transaction).rollback();
        verify(transaction, never()).commit();
    }

    /**
     * Garante que falhas durante o commit disparam rollback e propagam o erro original.
     */
    @Test
    void deveFazerRollbackQuandoCommitFalhar() throws Exception {
        when(invocationContext.proceed()).thenReturn("ok");
        when(transaction.getStatus()).thenReturn(TransactionStatus.ACTIVE);
        doThrow(new RuntimeException("erro no commit")).when(transaction).commit();

        RuntimeException erro = assertThrows(
                RuntimeException.class,
                () -> transactionManager.handleTransaction(invocationContext)
        );

        assertEquals("erro no commit", erro.getMessage());
        verify(transaction).rollback();
    }

    /**
     * Garante que não ocorre commit quando a transação já não estiver ativa após o método.
     */
    @Test
    void naoDeveFazerCommitQuandoTransacaoJaEstiverEncerrada() throws Exception {
        when(invocationContext.proceed()).thenReturn("ok");
        when(transaction.getStatus()).thenReturn(TransactionStatus.COMMITTED);

        transactionManager.handleTransaction(invocationContext);

        verify(transaction, never()).commit();
        verify(transaction, never()).rollback();
    }
}
