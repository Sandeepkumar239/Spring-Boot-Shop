package com.interviewprep.shop;

import com.interviewprep.shop.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.cache.annotation.EnableCaching;

/**
 * @SpringBootApplication combines @Configuration + @EnableAutoConfiguration + @ComponentScan.
 *
 * Other annotations enabled here:
 *   @EnableCaching            -> @Cacheable / @CacheEvict on services
 *   @EnableConfigurationProperties -> binds 'app.*' yaml keys to AppProperties record
 *
 * @EnableJpaAuditing       lives on JpaConfig (excluded from @WebMvcTest slice).
 * @EnableMethodSecurity    (for @PreAuthorize) lives on SecurityConfig.
 */
@SpringBootApplication
@EnableCaching
@EnableConfigurationProperties(AppProperties.class)
public class ShopApplication {
    public static void main(String[] args) {
        SpringApplication.run(ShopApplication.class, args);
    }
}
