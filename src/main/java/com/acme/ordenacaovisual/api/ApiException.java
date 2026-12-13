package com.acme.ordenacaovisual.api;

import java.net.ConnectException;
import java.net.http.HttpTimeoutException;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ExecutionException;

/**
 * Erro de uma operação com a API, já com uma mensagem pronta para o usuário.
 *
 * Distingue dois casos:
 * - falha de comunicação (status 0): sem conexão, servidor fora do ar, timeout;
 * - resposta de erro do servidor (status HTTP 4xx/5xx).
 */
public class ApiException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** 0 quando a requisição nem chegou a ter resposta. */
    private final int status;

    public ApiException(int status, String mensagem, Throwable causa) {
        super(mensagem, causa);
        this.status = status;
    }

    public ApiException(int status, String mensagem) {
        this(status, mensagem, null);
    }

    public int getStatus() {
        return status;
    }

    public boolean isFalhaDeComunicacao() {
        return status == 0;
    }

    /**
     * Converte qualquer erro vindo de um CompletableFuture/HttpClient em
     * ApiException, desembrulhando CompletionException/ExecutionException.
     */
    public static ApiException de(Throwable erro) {
        Throwable causa = erro;
        while ((causa instanceof CompletionException || causa instanceof ExecutionException)
                && causa.getCause() != null) {
            causa = causa.getCause();
        }

        if (causa instanceof ApiException) {
            return (ApiException) causa;
        }
        if (causa instanceof HttpTimeoutException) {
            return new ApiException(0, "A API demorou demais para responder (tempo esgotado).", causa);
        }
        if (causa instanceof ConnectException) {
            return new ApiException(0, "Sem conexão com a API. Verifique a rede e tente novamente.", causa);
        }
        if (causa instanceof java.io.IOException) {
            return new ApiException(0, "Falha de comunicação com a API: " + causa.getMessage(), causa);
        }
        return new ApiException(0, "Erro inesperado: " + causa, causa);
    }
}
