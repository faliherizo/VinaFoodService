package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Arrays;
import java.util.Objects;

/** Contenu d'une photo de non-conformité : type de média et octets (copiés ; jamais affichés par {@code toString}). */
public final class ContenuPhotoVue {

    private final String typeMedia;
    private final byte[] octets;

    public ContenuPhotoVue(String typeMedia, byte[] octets) {
        this.typeMedia = Objects.requireNonNull(typeMedia, "typeMedia");
        this.octets = Arrays.copyOf(Objects.requireNonNull(octets, "octets"), octets.length);
    }

    public String typeMedia() {
        return typeMedia;
    }

    public byte[] octets() {
        return Arrays.copyOf(octets, octets.length);
    }
}
