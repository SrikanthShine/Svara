package com.svara.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    OpenAPI svaraOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Svara API")
                .version("v1")
                .description("API foundation for the Svara music platform."));
    }
}

