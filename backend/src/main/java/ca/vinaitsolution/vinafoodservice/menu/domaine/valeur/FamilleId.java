package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Famille d'aliments (poulet, bœuf…) : valeur du catalogue que le tenant désigne pour {@code menu.familles-aliments}. */
public record FamilleId(UUID valeur) {

    public FamilleId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
