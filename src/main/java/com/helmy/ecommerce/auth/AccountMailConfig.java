package com.helmy.ecommerce.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
public class AccountMailConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger(AccountMailConfig.class);

    @Bean
    ThreadPoolTaskExecutor accountMailExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(4);
        executor.setQueueCapacity(100);
        executor.setThreadNamePrefix("account-mail-");
        executor.setRejectedExecutionHandler((task, pool) ->
                LOGGER.warn("Account email queue is full; a new token can be requested"));
        return executor;
    }
}
