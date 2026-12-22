package com.egrisar.recettes.auth;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.egrisar.recettes.auth.mail.VerificationMailSender;

/**
 * Remplace l'envoi SMTP en test : le dernier code envoyé à chaque adresse est conservé.
 */
public class CapturingMailSender implements VerificationMailSender {

    private final Map<String, String> codes = new ConcurrentHashMap<>();

    @Override
    public void sendVerificationCode(String to, String code) {
        codes.put(to, code);
    }

    public String codeFor(String email) {
        return codes.get(email);
    }
}
