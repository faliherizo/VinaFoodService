package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Motif d'ajustement (valeur du catalogue que le tenant désigne pour les motifs, ADR 0005). */
public record MotifId(UUID valeur) {

    public MotifId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
