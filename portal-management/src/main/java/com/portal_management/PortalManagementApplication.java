package com.portal_management;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.kafka.annotation.EnableKafka;

@SpringBootApplication
@EnableKafka
public class PortalManagementApplication {

	public static void main(String[] args) {
		SpringApplication.run(PortalManagementApplication.class, args);
	}

}
