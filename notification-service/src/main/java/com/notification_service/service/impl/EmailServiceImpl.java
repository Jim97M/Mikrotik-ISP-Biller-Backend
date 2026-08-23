package com.notification_service.service.impl;
import com.notification_service.listener.EmailEventListener;
import com.resend.Resend;
import com.resend.services.emails.model.SendEmailRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import com.notification_service.service.EmailService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {

    private final Resend resend;

    @Value("${spring.resend.api-key}")
    private String apiKey;

    @Value("${spring.mail.from}")
    private String fromEmail;

    public void sendEmail(String to, String subject, String body) {
        Resend resend = new Resend(apiKey);
        resend.emails().send(
                SendEmailRequest.builder()
                        .from(fromEmail)
                        .to(to)
                        .subject(subject)
                        .html(body)
                        .build()
        );
    }

    class EmailSendingException extends RuntimeException {
        public EmailSendingException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
