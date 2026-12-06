package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Fournisseur du tenant (organisation partenaire de nature fournisseur) auquel un connecteur est rattaché (VF-28). */
public record FournisseurId(UUID valeur) {

    public FournisseurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
