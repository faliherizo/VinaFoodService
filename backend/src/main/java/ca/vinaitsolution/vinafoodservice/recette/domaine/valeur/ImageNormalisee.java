package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Arrays;
import java.util.Objects;

/**
 * Image prête à stocker : décodée, orientée, réduite et réencodée dans son format (ADR 0117). Ses octets sont ceux du réencodage,
 * jamais ceux du fichier déposé ; ils sont copiés à l'entrée et à la sortie, l'image restant immuable.
 */
public record ImageNormalisee(FormatImage format, byte[] octets, DimensionsImage dimensions) {

    public ImageNormalisee {
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(dimensions, "dimensions");
        octets = Objects.requireNonNull(octets, "octets").clone();
        if (octets.length == 0) {
            throw new IllegalArgumentException("une image normalisée a au moins un octet");
        }
    }

    @Override
    public byte[] octets() {
        return octets.clone();
    }

    public int taille() {
        return octets.length;
    }

    @Override
    public boolean equals(Object autre) {
        return autre instanceof ImageNormalisee image && format == image.format && dimensions.equals(image.dimensions)
                && Arrays.equals(octets, image.octets);
    }

    @Override
    public int hashCode() {
        return Objects.hash(format, dimensions, Arrays.hashCode(octets));
    }

    @Override
    public String toString() {
        return "ImageNormalisee[" + format + ", " + dimensions + ", " + octets.length + " octets]";
    }
}
