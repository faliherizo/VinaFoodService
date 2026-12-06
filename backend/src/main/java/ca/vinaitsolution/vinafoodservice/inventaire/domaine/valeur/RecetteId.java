package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Recette produite (référence logique vers le bottin) : sa composition donne les sorties de production (ADR 0131). */
public record RecetteId(UUID valeur) {

    public RecetteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
