package com.deividnn.feedreader.util;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Listener de ciclo de vida do ServletContext responsável por registrar inicialização e limpar drivers JDBC no shutdown.
 */
@WebListener
public class AppContext implements ServletContextListener {

    /** Logger estruturado para eventos do ciclo de vida do contexto web. */
    private static final Logger LOGGER = LoggerFactory.getLogger(AppContext.class);

    /**
     * Executado quando o contexto da aplicação web é inicializado no servidor.
     *
     * @param sce evento de inicialização do contexto servlet
     */
    @Override
    public void contextInitialized(ServletContextEvent sce) {
        LOGGER.info("Contexto da aplicação feedreader-jsf inicializado.");
    }

    /**
     * Executado ao encerrar a aplicação, desregistrando drivers JDBC carregados pelo classloader da aplicação.
     *
     * @param sce evento de encerramento do contexto servlet
     */
    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // Obtém o classloader da aplicação web para evitar desregistrar drivers globais do container
        ClassLoader webappClassLoader = Thread.currentThread().getContextClassLoader();
        // Percorre todos os drivers JDBC registrados no DriverManager
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            // Desregistra apenas drivers pertencentes a esta aplicação web
            if (driver.getClass().getClassLoader() == webappClassLoader) {
                try {
                    DriverManager.deregisterDriver(driver);
                    LOGGER.info("Driver JDBC desregistrado com sucesso: {}", driver);
                } catch (SQLException e) {
                    LOGGER.warn("Falha ao desregistrar o driver JDBC: {}", driver, e);
                }
            }
        }
    }
}
