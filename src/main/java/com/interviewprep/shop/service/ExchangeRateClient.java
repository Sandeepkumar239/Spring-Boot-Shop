package com.interviewprep.shop.service;

import io.github.resilience4j.retry.annotation.Retry;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Calls the public Frankfurter exchange-rate API and converts USD to INR.
 *
 * Demonstrates:
 *   - WebClient (reactive HTTP client) used in a synchronous codebase via .block()
 *   - Resilience4j @Retry — retries up to 3 times with 500ms backoff on transient errors
 *   - Fallback method — same signature + an extra Throwable parameter; invoked when all retries fail
 *
 * Configuration of the retry policy lives in application.yml under
 *   resilience4j.retry.instances.exchangeRate.
 */
@Service
public class ExchangeRateClient {

    private static final Logger log = LoggerFactory.getLogger(ExchangeRateClient.class);

    /** Used by the fallback when the live API is unreachable. */
    private static final BigDecimal FALLBACK_USD_TO_INR = new BigDecimal("83.50");

    private final WebClient webClient;

    public ExchangeRateClient(WebClient exchangeRateWebClient) {
        this.webClient = exchangeRateWebClient;
    }

    @Retry(name = "exchangeRate", fallbackMethod = "fallbackUsdToInr")
    public BigDecimal usdToInr(BigDecimal usdAmount) {
        FrankfurterResponse resp = webClient.get()
                .uri("/latest?from=USD&to=INR")
                .retrieve()
                .bodyToMono(FrankfurterResponse.class)
                .block(Duration.ofSeconds(3));
        if (resp == null || resp.rates() == null || resp.rates().get("INR") == null) {
            throw new IllegalStateException("Empty response from exchange-rate API");
        }
        BigDecimal rate = resp.rates().get("INR");
        log.debug("USD->INR live rate: {}", rate);
        return usdAmount.multiply(rate).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Fallback signature must match the original method + a trailing Throwable.
     * Invoked when all 3 retry attempts have been exhausted.
     */
    @SuppressWarnings("unused")
    public BigDecimal fallbackUsdToInr(BigDecimal usdAmount, Throwable t) {
        log.warn("Exchange-rate API unavailable after retries — using fallback rate {}. Cause: {}",
                FALLBACK_USD_TO_INR, t.toString());
        return usdAmount.multiply(FALLBACK_USD_TO_INR).setScale(2, RoundingMode.HALF_UP);
    }

    /** Subset of the Frankfurter API response we care about. */
    private record FrankfurterResponse(Map<String, BigDecimal> rates) {}
}
