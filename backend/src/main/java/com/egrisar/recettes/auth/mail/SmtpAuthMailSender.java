package com.egrisar.recettes.auth.mail;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class SmtpAuthMailSender implements AuthMailSender {

    private final JavaMailSender sender;

    public SmtpAuthMailSender(JavaMailSender sender) {
        this.sender = sender;
    }

    @Override
    public void sendVerificationCode(String to, String code) {
        send(to, "Votre code de vérification",
                "Votre code de vérification est : " + code
                        + "\n\nIl est valable 15 minutes. Si vous n'êtes pas à l'origine de cette demande, ignorez ce message.");
    }

    @Override
    public void sendPasswordReset(String to, String resetLink) {
        send(to, "Réinitialisation de votre mot de passe",
                "Pour choisir un nouveau mot de passe, ouvrez ce lien (valable 30 minutes) :\n\n"
                        + resetLink
                        + "\n\nSi vous n'êtes pas à l'origine de cette demande, ignorez ce message.");
    }

    private void send(String to, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("noreply@recettes.local");
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        sender.send(message);
    }
}
