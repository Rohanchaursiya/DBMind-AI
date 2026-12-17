package ai.dbmind.api.identity.web;

import ai.dbmind.api.shared.security.PublicEndpoints;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class IdentityPublicEndpoints implements PublicEndpoints {

    @Override
    public List<Endpoint> endpoints() {
        return List.of(
                Endpoint.post("/api/v1/auth/register"),
                Endpoint.post("/api/v1/auth/verify-email"),
                Endpoint.post("/api/v1/auth/verify-email/resend"),
                Endpoint.post("/api/v1/auth/password/forgot"),
                Endpoint.post("/api/v1/auth/password/reset"),
                Endpoint.post("/api/v1/auth/login"),
                Endpoint.post("/api/v1/auth/refresh"),
                Endpoint.post("/api/v1/auth/logout"));
    }
}
