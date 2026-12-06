package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Prestataire, organisation partenaire du tenant qui dessert des sites (référence logique vers le module organisation). */
public record PrestataireId(UUID valeur) {

    public PrestataireId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
