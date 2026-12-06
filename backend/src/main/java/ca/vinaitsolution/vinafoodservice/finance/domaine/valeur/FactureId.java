package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Facture fournisseur saisie dans le tenant. */
public record FactureId(UUID valeur) {

    public FactureId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
