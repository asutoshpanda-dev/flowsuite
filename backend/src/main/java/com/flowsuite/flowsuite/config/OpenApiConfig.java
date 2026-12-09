package com.flowsuite.flowsuite.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// Describes the API on the Swagger UI page and adds an "Authorize" button for the JWT.
@Configuration
public class OpenApiConfig {

    private static final String BEARER = "bearerAuth";

    @Bean
    public OpenAPI flowSuiteOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("FlowSuite API")
                        .version("v1")
                        .description("Multi-tenant project management API. Log in with /api/auth/login, "
                                + "then click Authorize and paste the accessToken."))
                .components(new Components().addSecuritySchemes(BEARER,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER));
    }
}
