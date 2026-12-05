package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;

/** Une photographie désignée dans sa recette : les deux identifiants voyagent ensemble jusqu'à la clé de stockage. */
public record ReferencePhoto(RecetteId recette, PhotoId photo) {

    public ReferencePhoto {
        Objects.requireNonNull(recette, "recette");
        Objects.requireNonNull(photo, "photo");
    }
}
