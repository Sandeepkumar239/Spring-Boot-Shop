package com.interviewprep.shop.config;

import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

/**
 * Centralised WebClient bean factory.
 *
 * Spring 6 / Boot 3 offers three HTTP clients:
 *   - RestTemplate  — synchronous, blocking, legacy (in maintenance mode)
 *   - WebClient     — non-blocking, reactive, used here
 *   - RestClient    — synchronous fluent API on top of HTTP request factories (newest, since Boot 3.2)
 *
 * Always set connect + response timeouts; the defaults are "wait forever".
 */
@Configuration
public class WebClientConfig {

    @Bean
    public WebClient exchangeRateWebClient() {
        HttpClient httpClient = HttpClient.create()
                .responseTimeout(Duration.ofSeconds(3));
        return WebClient.builder()
                .baseUrl("https://api.frankfurter.app")
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build();
    }
}
