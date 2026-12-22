package com.egrisar.recettes.auth.mail;

/**
 * Envoi du code de vérification. L'implémentation réelle passe par SMTP (Mailpit en local).
 */
public interface VerificationMailSender {

    void sendVerificationCode(String to, String code);
}
