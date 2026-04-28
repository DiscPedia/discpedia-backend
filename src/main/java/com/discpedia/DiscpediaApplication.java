package com.discpedia;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class DiscpediaApplication {

	public static void main(String[] args) {
		SpringApplication.run(DiscpediaApplication.class, args);
	}

}
