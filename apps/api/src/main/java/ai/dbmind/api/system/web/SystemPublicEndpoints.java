package ai.dbmind.api.system.web;

import ai.dbmind.api.shared.security.PublicEndpoints;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
class SystemPublicEndpoints implements PublicEndpoints {

    @Override
    public List<Endpoint> endpoints() {
        return List.of(Endpoint.get("/api/v1/meta"), Endpoint.get("/api/openapi.yaml"));
    }
}
