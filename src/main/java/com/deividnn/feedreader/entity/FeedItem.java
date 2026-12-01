package com.deividnn.feedreader.entity;

import java.io.Serializable;

/**
 * Registro imutável que representa um item lido de um feed RSS ou Atom para exibição na tela.
 *
 * @param titulo título da publicação no feed
 * @param descricao resumo ou conteúdo descritivo da publicação
 * @param dataPublicacao data/hora de publicação formatada para exibição
 * @param link endereço URL da matéria original
 */
public record FeedItem(
        String titulo,
        String descricao,
        String dataPublicacao,
        String link
) implements Serializable {

    /** Versão de serialização para compatibilidade com beans de escopo de visão. */
    private static final long serialVersionUID = 1L;
}
