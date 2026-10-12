package com.discpedia.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PortfolioConfig {

	@Bean
	Clock portfolioClock() {
		return Clock.systemUTC();
	}
}
