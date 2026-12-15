package lk.homefix.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

/**
 * Declares the HomeFix REST API metadata exposed by Swagger UI.
 *
 * <p>The application is available at {@code /swagger-ui.html} by default with
 * springdoc-openapi, once the Spring context is running.</p>
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "HomeFix API",
                version = "v1",
                description = "Location-aware repair and preventive maintenance REST API"
        )
)
public class OpenApiConfig {
}
