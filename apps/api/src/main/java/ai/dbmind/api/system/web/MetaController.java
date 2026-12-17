package ai.dbmind.api.system.web;

import ai.dbmind.contract.api.MetaApi;
import ai.dbmind.contract.model.DatabaseType;
import ai.dbmind.contract.model.Meta;
import java.util.Arrays;
import org.springframework.boot.info.BuildProperties;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
class MetaController implements MetaApi {

    private final String version;

    MetaController(BuildProperties build) {
        this.version = build.getVersion();
    }

    @Override
    public ResponseEntity<Meta> getMeta() {
        var supported = Arrays.stream(ai.dbmind.adapter.spi.DatabaseType.values())
                .map(type -> DatabaseType.fromValue(type.name()))
                .toList();
        return ResponseEntity.ok(new Meta(version, supported));
    }
}
