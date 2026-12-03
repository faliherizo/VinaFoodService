package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import java.util.Objects;

/** Taxe portée par une préfacture : taxe appliquée et son montant sur le sous-total. */
public record LigneTaxe(TaxeAppliquee taxe, Montant montant) {

    public LigneTaxe {
        Objects.requireNonNull(taxe, "taxe");
        Objects.requireNonNull(montant, "montant");
    }
}
