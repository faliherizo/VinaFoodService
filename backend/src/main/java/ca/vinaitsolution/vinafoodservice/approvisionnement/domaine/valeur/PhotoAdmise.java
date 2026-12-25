package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Arrays;
import java.util.Objects;

/** Photo admise et nettoyée de ses métadonnées (VF-91) : format, octets à déposer et leur empreinte SHA-256. */
public final class PhotoAdmise {

    private final FormatPhoto format;
    private final byte[] octets;
    private final String empreinte;

    public PhotoAdmise(FormatPhoto format, byte[] octets, String empreinte) {
        this.format = Objects.requireNonNull(format, "format");
        this.octets = Arrays.copyOf(Objects.requireNonNull(octets, "octets"), octets.length);
        this.empreinte = Objects.requireNonNull(empreinte, "empreinte");
    }

    public FormatPhoto format() {
        return format;
    }

    /** Copie des octets nettoyés. */
    public byte[] octets() {
        return Arrays.copyOf(octets, octets.length);
    }

    public int taille() {
        return octets.length;
    }

    public String empreinte() {
        return empreinte;
    }
}
