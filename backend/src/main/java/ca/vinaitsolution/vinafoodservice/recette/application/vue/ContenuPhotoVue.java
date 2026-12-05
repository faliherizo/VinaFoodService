package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.Arrays;
import java.util.Objects;

/** Binaire d'une photographie, avec le type média sous lequel le servir ; les octets sont copiés à l'entrée et à la sortie. */
public record ContenuPhotoVue(String typeMedia, byte[] octets) {

    public ContenuPhotoVue {
        Objects.requireNonNull(typeMedia, "typeMedia");
        octets = Objects.requireNonNull(octets, "octets").clone();
    }

    @Override
    public byte[] octets() {
        return octets.clone();
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof ContenuPhotoVue contenu && typeMedia.equals(contenu.typeMedia) && Arrays.equals(octets, contenu.octets);
    }

    @Override
    public int hashCode() {
        return Objects.hash(typeMedia, Arrays.hashCode(octets));
    }

    @Override
    public String toString() {
        return "ContenuPhotoVue[" + typeMedia + ", " + octets.length + " octets]";
    }
}
