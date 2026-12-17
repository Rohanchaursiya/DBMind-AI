package ai.dbmind.api.shared.security;

import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpMethod;

/**
 * Implemented by a module to declare which of its endpoints need no authentication. Keeps the
 * security configuration free of knowledge about individual modules.
 */
@FunctionalInterface
public interface PublicEndpoints {

    List<Endpoint> endpoints();

    record Endpoint(HttpMethod method, String pattern) {

        public Endpoint {
            Objects.requireNonNull(method, "method");
            Objects.requireNonNull(pattern, "pattern");
        }

        public static Endpoint get(String pattern) {
            return new Endpoint(HttpMethod.GET, pattern);
        }

        public static Endpoint post(String pattern) {
            return new Endpoint(HttpMethod.POST, pattern);
        }
    }
}
