package com.helmy.ecommerce.configuration;

import com.helmy.ecommerce.common.ApiError;
import com.helmy.ecommerce.common.ApiRoutes;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI customizeOpenAPI() {
        Components components = new Components().addSecuritySchemes("bearerAuth",
                new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT"));
        return new OpenAPI().info(new Info().title("Ecommerce API").version("1.0"))
                .components(components).addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }

    @Bean
    public OpenApiCustomizer roleBasedCustomizer() {
        return openApi -> {
            var schema = ModelConverters.getInstance(true).resolveAsResolvedSchema(new AnnotatedType(ApiError.class).resolveAsRef(true));
            schema.referencedSchemas.forEach(openApi.getComponents()::addSchemas);
            if (!schema.referencedSchemas.containsKey("ApiError")) {
                openApi.getComponents().addSchemas("ApiError", schema.schema);
            }
            openApi.getPaths().forEach((path, item) ->
                item.readOperationsMap().forEach((method, operation) -> {
                    if (!path.startsWith("/v1/")) {
                        operation.setDeprecated(true);
                    }
                    boolean publicOperation = ApiRoutes.isPublicCatalog(method.name(), path)
                            || ApiRoutes.isPublicAuth(method.name(), path);
                    if (publicOperation) {
                        operation.setSecurity(List.of());
                    } else {
                        operation.addExtension("x-roles", ApiRoutes.isAdmin(path) ? List.of("ADMIN") : List.of("USER", "ADMIN"));
                        error(operation, "401", "Authentication required");
                        error(operation, "403", "Access denied");
                    }
                    error(operation, "400", "Invalid request");
                    error(operation, "500", "Unexpected request failure");
                    if (ApiRoutes.canonical(path).startsWith("/auth/")) {
                        error(operation, "429", "Authentication rate limit exceeded");
                        if (path.endsWith("/login") || path.endsWith("/refresh")) {
                            error(operation, "401", "Invalid authentication credentials");
                        }
                    }
                    if (path.contains("/img/")) {
                        error(operation, "413", "Upload exceeds size limit");
                        error(operation, "502", "Image provider operation failed");
                    }
                }));
        };
    }

    private void error(Operation operation, String code, String description) {
        operation.getResponses().addApiResponse(code, new ApiResponse().description(description)
                .content(new Content().addMediaType("application/json",
                        new MediaType().schema(new Schema<>().$ref("#/components/schemas/ApiError")))));
    }
}
