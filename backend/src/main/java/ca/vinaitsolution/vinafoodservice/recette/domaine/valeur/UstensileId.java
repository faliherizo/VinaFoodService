package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Ustensile de service, valeur du catalogue désigné pour le rôle {@code recette.ustensiles} (ADR 0005). */
public record UstensileId(UUID valeur) {

    public UstensileId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
