package com.interviewprep.shop.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * @EnableJpaAuditing pulled out of the main app class so that @WebMvcTest
 * (which is JPA-less) doesn't try to create the jpaAuditingHandler bean.
 */
@Configuration
@EnableJpaAuditing
public class JpaConfig {
}
