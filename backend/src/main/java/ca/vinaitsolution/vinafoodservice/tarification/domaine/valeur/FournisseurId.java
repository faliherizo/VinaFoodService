package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Fournisseur : organisation partenaire de nature fournisseur (référence logique vers organisation). */
public record FournisseurId(UUID valeur) {

    public FournisseurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
