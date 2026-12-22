package com.egrisar.recettes.auth.mail;

import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class SmtpVerificationMailSender implements VerificationMailSender {

    private final JavaMailSender sender;

    public SmtpVerificationMailSender(JavaMailSender sender) {
        this.sender = sender;
    }

    @Override
    public void sendVerificationCode(String to, String code) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("noreply@recettes.local");
        message.setTo(to);
        message.setSubject("Votre code de vérification");
        message.setText("Votre code de vérification est : " + code
                + "\n\nIl est valable 15 minutes. Si vous n'êtes pas à l'origine de cette demande, ignorez ce message.");
        sender.send(message);
    }
}
