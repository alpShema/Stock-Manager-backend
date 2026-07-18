package com.example.dalyda_backend_stockmanager.configurations;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@OpenAPIDefinition(
        info = @Info(
                title = "Dalyda Stock Manager API",
                version = "1.0.0",
                description = """
                        REST API for the **Dalyda Stock Manager** system.

                        ## Overview
                        This API manages inventory stock, sales, customer debts, customer advances,
                        till cash transactions, expenses, and user accounts.

                        ## Authentication
                        All endpoints (except **Login** and **Forgot Password**) require a valid JWT Bearer token.

                        To authenticate:
                        1. Call `POST /api/v1/auth/login` with your email and password.
                        2. Copy the token from the `data` field of the response.
                        3. Click the **Authorize** button 🔒 at the top of this page.
                        4. Enter: `Bearer <your-token>` and click **Authorize**.

                        ## Role Permissions
                        | Role | Access Level |
                        |------|-------------|
                        | `USER` | View stock, create sales, add debts/advances, view own data |
                        | `ADMIN` | Everything USER can + update/delete debts/advances, view financial amounts, export Excel |
                        | `SUPER_ADMIN` | Full access — add/update/delete stock, manage users, all audit trails |

                        ## Response Format
                        All responses follow a consistent envelope:
                        ```json
                        {
                          "message": "descriptive message",
                          "data": { }
                        }
                        ```

                        ## Error Codes
                        | Status | Meaning |
                        |--------|---------|
                        | 400 | Validation error or bad request body |
                        | 401 | Missing or invalid JWT token |
                        | 403 | Valid token but insufficient role |
                        | 404 | Resource not found |
                        | 409 | Conflict — duplicate, insufficient stock, or business rule violation |
                        | 500 | Unexpected server error |
                        """,
                contact = @Contact(
                        name = "Dalyda Support",
                        email = "support@dalyda.com"
                )
        ),
        servers = {
                @Server(url = "http://localhost:8087", description = "Local Development"),
                @Server(url = "http://localhost:8087", description = "Docker (app + PostgreSQL)")
        }
)
@SecurityScheme(
        name = "bearerAuth",
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        in = SecuritySchemeIn.HEADER,
        description = "Enter your JWT token. Obtain it from POST /api/v1/auth/login. " +
                "Paste the value of the `data` field — do not include 'Bearer' prefix here."
)
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
