package ai.dbmind.api.discovery.domain;

import ai.dbmind.api.shared.error.NotFoundException;

public class DiscoveryRunNotFoundException extends NotFoundException {

    public DiscoveryRunNotFoundException() {
        super("discovery.run_not_found", "This discovery run does not exist.");
    }
}
