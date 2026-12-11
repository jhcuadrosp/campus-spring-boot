package edu.jhcp.springboot.commerce.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

// Spring encuentra esta configuración porque está bajo el paquete de DemoApplication.
// La dependencia ya habilita la documentación: esta clase personaliza su presentación.
@io.swagger.v3.oas.annotations.security.SecurityScheme(name = "bearerAuth",
        type = io.swagger.v3.oas.annotations.enums.SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
@Configuration
@OpenAPIDefinition(info = @Info(
        title = "Commerce API",
        version = "1.0",
        description = "Catálogo didáctico. Sesión 09: catálogo público, escrituras ADMIN y acceso desde Live Server.",
        contact = @Contact(name = "@JavierCuadrosTech")
))
public class OpenApiConfig {
    // No crea endpoints de negocio ni altera la base de datos.
}
