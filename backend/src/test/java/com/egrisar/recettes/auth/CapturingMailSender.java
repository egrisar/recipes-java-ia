package com.egrisar.recettes.auth;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.egrisar.recettes.auth.mail.AuthMailSender;

/**
 * Remplace l'envoi SMTP en test : garde le dernier code et le dernier lien envoyés à chaque adresse.
 */
public class CapturingMailSender implements AuthMailSender {

    private final Map<String, String> codes = new ConcurrentHashMap<>();
    private final Map<String, String> resetLinks = new ConcurrentHashMap<>();

    @Override
    public void sendVerificationCode(String to, String code) {
        codes.put(to, code);
    }

    @Override
    public void sendPasswordReset(String to, String resetLink) {
        resetLinks.put(to, resetLink);
    }

    public String codeFor(String email) {
        return codes.get(email);
    }

    public String resetLinkFor(String email) {
        return resetLinks.get(email);
    }
}
