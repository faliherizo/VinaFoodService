package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Identifiant d'un fournisseur : organisation partenaire de nature fournisseur (référence logique vers organisation). */
public record FournisseurId(UUID valeur) {

    public FournisseurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
