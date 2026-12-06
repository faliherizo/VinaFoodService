package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Fournisseur (organisation partenaire) à qui la commande est adressée ; référence logique. */
public record FournisseurId(UUID valeur) {

    public FournisseurId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
