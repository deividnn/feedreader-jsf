package com.deividnn.feedreader.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Entidade JPA que representa um feed RSS cadastrado no banco de dados.
 */
@Entity
@Table(name = "feed")
public class Feed implements Serializable {

    /** Versão de serialização para compatibilidade em sessões e escopos CDI/Faces. */
    private static final long serialVersionUID = 1L;

    /** Identificador único gerado automaticamente pela coluna identity do banco. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Descrição amigável do feed RSS exibida nas listagens e cabeçalhos. */
    @Column(length = 100, nullable = false)
    private String descricao;

    /** Data e hora do último cadastro ou atualização do feed. */
    @Column(nullable = false)
    private LocalDateTime datahora;

    /** Endereço URL completo do documento RSS ou Atom. */
    @Column(length = 200, nullable = false)
    private String url;

    /**
     * Construtor padrão sem argumentos exigido pela especificação Jakarta Persistence.
     */
    public Feed() {
    }

    /**
     * Retorna o identificador único do feed.
     *
     * @return identificador numérico do feed ou {@code null} se ainda não persistido
     */
    public Long getId() {
        return id;
    }

    /**
     * Define o identificador único do feed.
     *
     * @param id identificador numérico do feed
     */
    public void setId(Long id) {
        this.id = id;
    }

    /**
     * Retorna a descrição do feed.
     *
     * @return descrição textual do feed
     */
    public String getDescricao() {
        return descricao;
    }

    /**
     * Define a descrição do feed.
     *
     * @param descricao descrição textual do feed
     */
    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    /**
     * Retorna a data e hora de registro ou atualização do feed.
     *
     * @return data e hora local do registro
     */
    public LocalDateTime getDatahora() {
        return datahora;
    }

    /**
     * Define a data e hora de registro ou atualização do feed.
     *
     * @param datahora data e hora local do registro
     */
    public void setDatahora(LocalDateTime datahora) {
        this.datahora = datahora;
    }

    /**
     * Retorna a URL do feed RSS.
     *
     * @return endereço URL do feed
     */
    public String getUrl() {
        return url;
    }

    /**
     * Define a URL do feed RSS.
     *
     * @param url endereço URL do feed
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * Calcula o código hash baseado exclusivamente no identificador da entidade.
     *
     * @return valor inteiro de hash
     */
    @Override
    public int hashCode() {
        // Usa fator primo fixo combinado ao hash do ID
        int hash = 3;
        hash = 79 * hash + Objects.hashCode(this.id);
        return hash;
    }

    /**
     * Compara duas instâncias de {@link Feed} considerando igualdade de classe e identificador.
     *
     * @param obj objeto a comparar
     * @return {@code true} se ambos representarem o mesmo feed
     */
    @Override
    public boolean equals(Object obj) {
        // Verifica referência idêntica em memória
        if (this == obj) {
            return true;
        }
        // Rejeita nulos ou tipos diferentes
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        // Compara o identificador de forma segura contra nulos
        final Feed other = (Feed) obj;
        return Objects.equals(this.id, other.id);
    }

    /**
     * Retorna uma representação textual resumida do feed para depuração e logs.
     *
     * @return texto contendo id, descrição e URL do feed
     */
    @Override
    public String toString() {
        return "Feed{id=" + id + ", descricao='" + descricao + "', url='" + url + "'}";
    }
}
