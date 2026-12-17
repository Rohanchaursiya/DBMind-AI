package ai.dbmind.api.connection.domain;

import java.util.Arrays;
import java.util.Objects;

/** An encrypted {@link ConnectionSecret}. Only the credential vault can open it. */
public record SealedSecret(byte[] ciphertext) {

    public SealedSecret {
        Objects.requireNonNull(ciphertext, "ciphertext");
        ciphertext = ciphertext.clone();
    }

    @Override
    public byte[] ciphertext() {
        return ciphertext.clone();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof SealedSecret that && Arrays.equals(ciphertext, that.ciphertext);
    }

    @Override
    public int hashCode() {
        return Arrays.hashCode(ciphertext);
    }

    @Override
    public String toString() {
        return "SealedSecret[" + ciphertext.length + " bytes]";
    }
}
