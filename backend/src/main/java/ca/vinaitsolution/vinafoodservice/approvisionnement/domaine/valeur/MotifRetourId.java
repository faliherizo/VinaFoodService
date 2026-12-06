package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Motif d'un retour au fournisseur : valeur du catalogue que le tenant désigne pour {@code approvisionnement.motifs-retour} (ADR 0005). */
public record MotifRetourId(UUID valeur) {

    public MotifRetourId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
