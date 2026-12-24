package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Arrays;
import java.util.Objects;

/** Contenu d'une photo de non-conformité : type de média et octets, copiés à l'entrée et à la lecture. */
public record ContenuPhotoVue(String typeMedia, byte[] octets) {

    public ContenuPhotoVue {
        Objects.requireNonNull(typeMedia, "typeMedia");
        octets = Arrays.copyOf(Objects.requireNonNull(octets, "octets"), octets.length);
    }

    @Override
    public byte[] octets() {
        return Arrays.copyOf(octets, octets.length);
    }
}
