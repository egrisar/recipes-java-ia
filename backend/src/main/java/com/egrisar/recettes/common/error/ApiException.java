package com.egrisar.recettes.common.error;

import org.springframework.http.HttpStatus;

/**
 * Erreur métier : le statut HTTP et le code stable sont renvoyés au format RFC 7807.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }
}
