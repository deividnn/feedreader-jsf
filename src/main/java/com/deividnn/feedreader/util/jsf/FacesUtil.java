package com.deividnn.feedreader.util.jsf;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;
import org.primefaces.PrimeFaces;

/**
 * Classe utilitária para envio de mensagens de feedback e atualização AJAX de componentes Jakarta Faces/PrimeFaces.
 */
public final class FacesUtil {

    /**
     * Construtor privado para impedir a instanciação desta classe utilitária.
     */
    private FacesUtil() {
    }

    /**
     * Adiciona uma mensagem informativa (INFO) ao contexto atual do Jakarta Faces.
     *
     * @param texto mensagem a ser exibida ao usuário
     */
    public static void mensagem(String texto) {
        adicionarMensagem(FacesMessage.SEVERITY_INFO, texto);
    }

    /**
     * Adiciona uma mensagem de aviso (WARN) ao contexto atual do Jakarta Faces.
     *
     * @param texto mensagem de alerta a ser exibida ao usuário
     */
    public static void mensagemAviso(String texto) {
        adicionarMensagem(FacesMessage.SEVERITY_WARN, texto);
    }

    /**
     * Adiciona uma mensagem de erro (ERROR) ao contexto atual do Jakarta Faces.
     *
     * @param texto mensagem de erro a ser exibida ao usuário
     */
    public static void mensagemErro(String texto) {
        adicionarMensagem(FacesMessage.SEVERITY_ERROR, texto);
    }

    /**
     * Solicita ao PrimeFaces a atualização AJAX de um componente ou formulário pelo seu ID.
     *
     * @param id identificador do componente na árvore JSF
     */
    public static void atualizaForm(String id) {
        // Verifica se existe um FacesContext e uma instância PrimeFaces ativos antes de disparar o update
        FacesContext context = FacesContext.getCurrentInstance();
        PrimeFaces current = PrimeFaces.current();
        if (context != null && current != null && current.ajax() != null) {
            current.ajax().update(id);
        }
    }

    /**
     * Registra uma {@link FacesMessage} global quando houver um {@link FacesContext} ativo.
     *
     * @param severidade nível de severidade da mensagem
     * @param texto texto exibido como resumo e detalhe
     */
    private static void adicionarMensagem(FacesMessage.Severity severidade, String texto) {
        // Obtém o contexto Faces da thread atual
        FacesContext context = FacesContext.getCurrentInstance();
        if (context != null) {
            context.addMessage(null, new FacesMessage(severidade, texto, texto));
        }
    }
}
