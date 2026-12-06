package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.List;
import java.util.Objects;

/** Repas d'un jour de menu approuvé : son type et les recettes offertes, dans l'ordre servi. */
public record RepasPrevu(TypeRepasId type, List<RecetteId> recettes) {

    public RepasPrevu {
        Objects.requireNonNull(type, "type");
        recettes = List.copyOf(recettes);
    }
}
