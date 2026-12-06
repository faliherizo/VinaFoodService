package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Type de service de traiteur : valeur du catalogue que le tenant désigne pour « traiteur.types » (ADR 0005). */
public record TypeTraiteurId(UUID valeur) {

    public TypeTraiteurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
