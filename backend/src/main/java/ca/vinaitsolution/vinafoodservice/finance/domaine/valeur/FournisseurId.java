package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Fournisseur, organisation partenaire du tenant (référence logique vers le module organisation). */
public record FournisseurId(UUID valeur) {

    public FournisseurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
