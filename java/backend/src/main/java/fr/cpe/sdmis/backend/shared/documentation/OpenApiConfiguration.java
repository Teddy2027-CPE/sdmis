package fr.cpe.sdmis.backend.shared.documentation;

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@SecurityScheme(
        name = OpenApiConfiguration.BEARER_SCHEME,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT")
class OpenApiConfiguration {

    static final String BEARER_SCHEME = "keycloak";

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("API SDMIS").version("v1"))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }
}
