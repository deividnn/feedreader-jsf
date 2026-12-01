package com.deividnn.feedreader.bean;

import com.deividnn.feedreader.dao.FeedDAO;
import com.deividnn.feedreader.entity.Feed;
import com.deividnn.feedreader.entity.FeedItem;
import com.deividnn.feedreader.service.FeedReaderService;
import com.deividnn.feedreader.util.jsf.FacesUtil;
import jakarta.annotation.PostConstruct;
import jakarta.faces.view.ViewScoped;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Managed bean de escopo de visão que controla o CRUD e a leitura de feeds RSS na página principal.
 */
@Named("feedBean")
@ViewScoped
public class FeedBean implements Serializable {

    /** Versão de serialização exigida para beans em escopo {@link ViewScoped}. */
    private static final long serialVersionUID = 1L;

    /** Logger estruturado para auditoria e diagnóstico de erros do bean. */
    private static final Logger LOGGER = LoggerFactory.getLogger(FeedBean.class);

    /** DAO responsável pela persistência de feeds no banco de dados. */
    @Inject
    private FeedDAO feedDAO;

    /** Serviço responsável pela leitura e conversão de feeds RSS/Atom. */
    @Inject
    private FeedReaderService feedReaderService;

    /** Feed atualmente selecionado para cadastro, edição ou visualização. */
    private Feed feed;

    /** Lista de feeds cadastrados exibida na tabela principal. */
    private List<Feed> feeds;

    /** Lista de itens carregados do feed RSS atualmente em visualização. */
    private List<FeedItem> itensFeed = Collections.emptyList();

    /** Indica se a interface está no modo de cadastro/edição de feed. */
    private boolean edicao;

    /** Indica se a interface está no modo de leitura do conteúdo de um feed. */
    private boolean verfeed;

    /**
     * Construtor padrão sem argumentos exigido pelo CDI.
     */
    public FeedBean() {
    }

    /**
     * Construtor auxiliar para injeção direta de dependências em testes unitários.
     *
     * @param feedDAO DAO de persistência de feeds
     * @param feedReaderService serviço de leitura de feeds RSS
     */
    public FeedBean(FeedDAO feedDAO, FeedReaderService feedReaderService) {
        this.feedDAO = feedDAO;
        this.feedReaderService = feedReaderService;
    }

    /**
     * Inicializa o estado padrão da tela e carrega a listagem inicial de feeds cadastrados.
     */
    @PostConstruct
    public void init() {
        edicao = false;
        verfeed = false;
        itensFeed = Collections.emptyList();
        carregarFeeds();
    }

    /**
     * Carrega os itens RSS do feed selecionado e alterna a tela para o modo de visualização.
     *
     * @param selecionado feed escolhido pelo usuário para leitura
     */
    public void ver(Feed selecionado) {
        this.feed = selecionado;
        this.edicao = false;
        this.verfeed = true;
        try {
            // Consulta e converte os itens publicados na URL do feed selecionado
            this.itensFeed = feedReaderService.lerFeed(selecionado.getUrl());
        } catch (Exception e) {
            // Registra o erro no log e informa o usuário sem quebrar a renderização da página
            LOGGER.error("Erro ao ler o feed '{}' na URL '{}'.", selecionado.getDescricao(), selecionado.getUrl(), e);
            this.itensFeed = Collections.emptyList();
            FacesUtil.mensagemErro("Não foi possível carregar o feed: " + e.getMessage());
        }
    }

    /**
     * Salva um novo feed ou atualiza um feed existente, normalizando descrição e data/hora.
     */
    public void salvar() {
        try {
            // Atualiza data/hora do registro e padroniza descrição em maiúsculas
            feed.setDatahora(LocalDateTime.now());
            feed.setDescricao(feed.getDescricao().trim().toUpperCase(Locale.ROOT));
            feed.setUrl(feed.getUrl().trim());

            // Decide entre inserção e atualização conforme presença do identificador
            if (feed.getId() == null) {
                feedDAO.inserir(feed);
                FacesUtil.mensagem("Feed " + feed.getDescricao() + " salvo com sucesso.");
            } else {
                feedDAO.atualizar(feed);
                FacesUtil.mensagemAviso("Feed " + feed.getDescricao() + " atualizado com sucesso.");
            }
            edicao = false;
        } catch (Exception e) {
            // Registra detalhes técnicos no log e apresenta mensagem clara ao usuário
            LOGGER.error("Erro ao salvar o feed.", e);
            FacesUtil.mensagemErro("Erro ao salvar o feed: " + e.getMessage());
        } finally {
            carregarFeeds();
            FacesUtil.atualizaForm("form");
        }
    }

    /**
     * Exclui o feed selecionado do banco de dados e recarrega a tabela.
     *
     * @param selecionado feed a ser removido
     */
    public void excluir(Feed selecionado) {
        try {
            // Guarda a descrição antes da exclusão para exibir na confirmação
            String desc = selecionado.getDescricao();
            feedDAO.excluir(selecionado);
            FacesUtil.mensagemAviso("Feed " + desc + " excluído com sucesso.");
        } catch (Exception e) {
            LOGGER.error("Erro ao excluir o feed {}.", selecionado, e);
            FacesUtil.mensagemErro("Erro ao excluir o feed: " + e.getMessage());
        } finally {
            carregarFeeds();
            FacesUtil.atualizaForm("form");
        }
    }

    /**
     * Abre o formulário em modo de edição para inserção de um novo feed.
     */
    public void editar() {
        feed = new Feed();
        edicao = true;
        verfeed = false;
        itensFeed = Collections.emptyList();
    }

    /**
     * Abre o formulário em modo de edição preenchido com os dados do feed selecionado.
     *
     * @param selecionado feed a ser editado
     */
    public void editar(Feed selecionado) {
        feed = selecionado;
        edicao = true;
        verfeed = false;
        itensFeed = Collections.emptyList();
    }

    /**
     * Cancela a edição ou a visualização de feed e retorna para a listagem principal.
     */
    public void cancelar() {
        edicao = false;
        verfeed = false;
        itensFeed = Collections.emptyList();
    }

    /**
     * Recarrega a lista de feeds a partir do DAO de forma segura.
     */
    private void carregarFeeds() {
        try {
            feeds = feedDAO.listar();
        } catch (Exception e) {
            LOGGER.error("Erro ao listar feeds cadastrados.", e);
            feeds = Collections.emptyList();
            FacesUtil.mensagemErro("Erro ao carregar a lista de feeds.");
        }
    }

    /**
     * Retorna o feed atualmente selecionado.
     *
     * @return feed em edição ou visualização
     */
    public Feed getFeed() {
        return feed;
    }

    /**
     * Define o feed atualmente selecionado.
     *
     * @param feed feed em edição ou visualização
     */
    public void setFeed(Feed feed) {
        this.feed = feed;
    }

    /**
     * Retorna a lista de feeds cadastrados.
     *
     * @return lista de feeds
     */
    public List<Feed> getFeeds() {
        return feeds;
    }

    /**
     * Define a lista de feeds cadastrados.
     *
     * @param feeds lista de feeds
     */
    public void setFeeds(List<Feed> feeds) {
        this.feeds = feeds;
    }

    /**
     * Retorna os itens RSS carregados do feed atualmente visualizado.
     *
     * @return lista de {@link FeedItem}
     */
    public List<FeedItem> getItensFeed() {
        return itensFeed;
    }

    /**
     * Define os itens RSS carregados para exibição.
     *
     * @param itensFeed lista de {@link FeedItem}
     */
    public void setItensFeed(List<FeedItem> itensFeed) {
        this.itensFeed = itensFeed;
    }

    /**
     * Indica se o formulário de cadastro/edição está ativo.
     *
     * @return {@code true} quando em modo de edição
     */
    public boolean isEdicao() {
        return edicao;
    }

    /**
     * Define o estado do modo de edição.
     *
     * @param edicao {@code true} para exibir o formulário de edição
     */
    public void setEdicao(boolean edicao) {
        this.edicao = edicao;
    }

    /**
     * Indica se o painel de visualização de itens do feed está ativo.
     *
     * @return {@code true} quando em modo de visualização
     */
    public boolean isVerfeed() {
        return verfeed;
    }

    /**
     * Define o estado do modo de visualização de feed.
     *
     * @param verfeed {@code true} para exibir o painel de leitura
     */
    public void setVerfeed(boolean verfeed) {
        this.verfeed = verfeed;
    }
}
