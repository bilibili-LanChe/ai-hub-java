package com.aihub.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${ai-hub.python-service-url}")
    private String pythonServiceUrl;

    @Value("${ai-hub.internal-api-key}")
    private String internalApiKey;

    @Bean
    public WebClient aiServiceWebClient() {
        return WebClient.builder()
                .baseUrl(pythonServiceUrl)
                .defaultHeader("X-Internal-Key", internalApiKey)
                .codecs(c -> c.defaultCodecs().maxInMemorySize(10 * 1024 * 1024)) // 10MB
                .build();
    }
}
