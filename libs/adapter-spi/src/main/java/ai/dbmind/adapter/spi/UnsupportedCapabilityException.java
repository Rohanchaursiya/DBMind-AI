package ai.dbmind.adapter.spi;

public class UnsupportedCapabilityException extends RuntimeException {

    private final Capability capability;

    public UnsupportedCapabilityException(Capability capability, String reason) {
        super(capability + " is not supported: " + reason);
        this.capability = capability;
    }

    public Capability capability() {
        return capability;
    }
}
