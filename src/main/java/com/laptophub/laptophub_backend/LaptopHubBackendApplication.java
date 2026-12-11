package com.laptophub.laptophub_backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class LaptopHubBackendApplication {

	public static void main(String[] args) {

		SpringApplication.run(
				LaptopHubBackendApplication.class,
				args
		);
	}
}