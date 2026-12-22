package com.egrisar.recettes.auth.mail;

/**
 * Envoi des e-mails d'authentification. L'implémentation réelle passe par SMTP (Mailpit en local).
 */
public interface AuthMailSender {

    void sendVerificationCode(String to, String code);

    void sendPasswordReset(String to, String resetLink);
}
