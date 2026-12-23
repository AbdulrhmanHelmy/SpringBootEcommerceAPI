package com.helmy.ecommerce.configuration;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "ecommerce.jobs.enabled", havingValue = "true", matchIfMissing = true)
public class BackgroundJobsConfiguration {}
