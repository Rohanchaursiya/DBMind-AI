package ai.dbmind.api.system;

import ai.dbmind.adapter.spi.DatabaseType;
import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/meta")
class MetaController {

    record MetaResponse(String version, List<DatabaseType> supportedDatabases) {}

    @GetMapping
    MetaResponse meta() {
        return new MetaResponse("0.1.0", Arrays.asList(DatabaseType.values()));
    }
}
