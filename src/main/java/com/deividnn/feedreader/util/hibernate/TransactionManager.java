package com.deividnn.feedreader.util.hibernate;

import jakarta.inject.Inject;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import java.io.Serializable;
import org.hibernate.Session;
import org.hibernate.Transaction;
import org.hibernate.resource.transaction.spi.TransactionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Interceptador CDI responsável por abrir, confirmar (commit) ou desfazer (rollback) transações Hibernate.
 */
@Interceptor
@Transactional
public class TransactionManager implements Serializable {

    /** Versão de serialização exigida para interceptadores ligados a beans passiváveis. */
    private static final long serialVersionUID = 1L;

    /** Logger estruturado para registro de falhas transacionais. */
    private static final Logger LOGGER = LoggerFactory.getLogger(TransactionManager.class);

    /** Gerenciador de sessão Hibernate por requisição injetado via CDI. */
    @Inject
    private HibernateSF sessionFactory;

    /**
     * Construtor padrão sem argumentos exigido pelo container CDI.
     */
    public TransactionManager() {
    }

    /**
     * Construtor auxiliar para injeção direta em testes unitários.
     *
     * @param sessionFactory gerenciador de sessão Hibernate
     */
    TransactionManager(HibernateSF sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    /**
     * Intercepta a execução de métodos anotados com {@link Transactional}, gerenciando o ciclo transacional.
     *
     * @param context contexto de invocação do método interceptado
     * @return resultado retornado pelo método interceptado
     * @throws Exception propaga qualquer exceção ocorrida na execução ou no commit
     */
    @AroundInvoke
    public Object handleTransaction(InvocationContext context) throws Exception {
        // Obtém a sessão Hibernate associada à requisição atual
        Session session = sessionFactory.getCurrentSession();
        // Referência para a transação iniciada neste escopo
        Transaction tx = null;
        try {
            // Inicia a transação antes de executar o método alvo
            tx = session.beginTransaction();
            // Executa o método interceptado e guarda o resultado
            Object result = context.proceed();
            // Confirma a transação se ainda estiver ativa
            if (tx.getStatus() == TransactionStatus.ACTIVE) {
                tx.commit();
            }
            return result;
        } catch (Exception e) {
            // Realiza rollback seguro caso a transação ainda possa ser revertida
            if (tx != null && tx.getStatus().canRollback()) {
                try {
                    tx.rollback();
                } catch (Exception rollbackEx) {
                    LOGGER.error("Erro ao executar rollback da transação.", rollbackEx);
                }
            }
            // Propaga a exceção original para a camada chamadora
            throw e;
        }
    }
}
