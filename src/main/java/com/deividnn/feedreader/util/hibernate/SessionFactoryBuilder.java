package com.deividnn.feedreader.util.hibernate;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Singleton;
import java.util.HashMap;
import java.util.Map;
import org.hibernate.SessionFactory;
import org.hibernate.boot.Metadata;
import org.hibernate.boot.MetadataSources;
import org.hibernate.boot.registry.StandardServiceRegistry;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Construtor singleton responsável por inicializar, expor via CDI e encerrar a {@link SessionFactory} do Hibernate.
 */
@Singleton
public class SessionFactoryBuilder {

    /** Logger estruturado para eventos de inicialização e encerramento do Hibernate. */
    private static final Logger LOGGER = LoggerFactory.getLogger(SessionFactoryBuilder.class);

    /** Instância única da fábrica de sessões compartilhada por toda a aplicação. */
    private SessionFactory sessionFactory;

    /**
     * Constrói a {@link SessionFactory} na inicialização do bean, aplicando sobrescritas de ambiente sobre o XML.
     */
    @PostConstruct
    void buildSessionFactory() {
        // Carrega as configurações base de hibernate.cfg.xml
        StandardServiceRegistryBuilder registryBuilder = new StandardServiceRegistryBuilder().configure();
        // Aplica propriedades dinâmicas vindas de System Properties ou variáveis de ambiente
        Map<String, Object> overrides = resolveEnvironmentOverrides();
        if (!overrides.isEmpty()) {
            registryBuilder.applySettings(overrides);
        }

        // Constrói o registro de serviços do Hibernate
        final StandardServiceRegistry standardServiceRegistry = registryBuilder.build();
        try {
            // Compila os metadados das entidades mapeadas e instancia a SessionFactory
            Metadata metadata = new MetadataSources(standardServiceRegistry).buildMetadata();
            sessionFactory = metadata.buildSessionFactory();
            LOGGER.info("Hibernate SessionFactory inicializada com sucesso.");
        } catch (Exception e) {
            // Libera recursos do registro em caso de erro na inicialização
            StandardServiceRegistryBuilder.destroy(standardServiceRegistry);
            LOGGER.error("Falha ao inicializar a SessionFactory do Hibernate.", e);
            throw new ExceptionInInitializerError(e);
        }
    }

    /**
     * Resolve sobrescritas opcionais de configuração de banco de dados a partir de propriedades de sistema ou ambiente.
     *
     * @return mapa de propriedades Hibernate sobrescritas
     */
    static Map<String, Object> resolveEnvironmentOverrides() {
        // Mapa que receberá apenas as propriedades efetivamente informadas
        Map<String, Object> overrides = new HashMap<>();
        putIfPresent(overrides, "hibernate.connection.driver_class", readSetting("DB_DRIVER"));
        putIfPresent(overrides, "hibernate.connection.url", readSetting("DB_URL"));
        putIfPresent(overrides, "hibernate.connection.username", readSetting("DB_USER"));
        putIfPresent(overrides, "hibernate.connection.password", readSetting("DB_PASSWORD"));
        putIfPresent(overrides, "hibernate.hbm2ddl.auto", readSetting("HIBERNATE_HBM2DDL"));
        putIfPresent(overrides, "hibernate.show_sql", readSetting("HIBERNATE_SHOW_SQL"));
        return overrides;
    }

    /**
     * Lê uma configuração priorizando System Property (útil em testes) e recorrendo à variável de ambiente.
     *
     * @param key nome da propriedade ou variável de ambiente
     * @return valor configurado ou {@code null} se ausente
     */
    private static String readSetting(String key) {
        // Prioriza propriedade de sistema da JVM (ex.: -DDB_URL=...)
        String sysProp = System.getProperty(key);
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp;
        }
        // Recorre à variável de ambiente do sistema operacional ou container
        String envVar = System.getenv(key);
        return (envVar != null && !envVar.isBlank()) ? envVar : null;
    }

    /**
     * Adiciona uma chave ao mapa apenas quando o valor não for nulo.
     *
     * @param target mapa de destino
     * @param hibernateKey nome da propriedade do Hibernate
     * @param value valor resolvido
     */
    private static void putIfPresent(Map<String, Object> target, String hibernateKey, String value) {
        if (value != null) {
            target.put(hibernateKey, value);
        }
    }

    /**
     * Produtor CDI que disponibiliza a {@link SessionFactory} para injeção em outros beans.
     *
     * @return instância ativa da {@link SessionFactory}
     */
    @Produces
    public SessionFactory getSessionFactory() {
        return sessionFactory;
    }

    /**
     * Fecha a {@link SessionFactory} de forma segura durante o encerramento da aplicação.
     */
    @PreDestroy
    void destroySessionFactory() {
        if (sessionFactory != null && !sessionFactory.isClosed()) {
            sessionFactory.close();
            LOGGER.info("Hibernate SessionFactory encerrada.");
        }
    }
}
