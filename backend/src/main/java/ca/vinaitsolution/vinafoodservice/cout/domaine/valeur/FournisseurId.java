package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Fournisseur : organisation partenaire du tenant, référence logique. */
public record FournisseurId(UUID valeur) {

    public FournisseurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
