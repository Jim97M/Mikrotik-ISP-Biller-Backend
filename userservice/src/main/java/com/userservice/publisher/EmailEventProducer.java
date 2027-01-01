package com.userservice.publisher;

import com.userservice.event.EmailRequestEvent;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
@Component
public class EmailEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public EmailEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void sendOtpEmail(String email, String otp) {

        String subject = "Your Login Verification Code";

        String body = """
                Hello,

                Your login verification code is: %s

                This code expires in 5 minutes.

                If you did not request this code, please ignore this email.

                Regards,
                MikroTik ISP Biller
                """.formatted(otp);

        EmailRequestEvent event =
                new EmailRequestEvent(email, subject, body);

        kafkaTemplate.send("email-request-topic", email, event);
    }
}
