package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/** Facture vue par le journal (EF-51) : numéro, site, devise, montant facturé et débours déjà saisis ; son solde à payer. */
public record SoldeFacture(String numero, SiteId site, Devise devise, BigDecimal montant, BigDecimal debourse) {

    public SoldeFacture {
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(devise, "devise");
        Objects.requireNonNull(montant, "montant");
        Objects.requireNonNull(debourse, "debourse");
    }

    public BigDecimal solde() {
        return montant.subtract(debourse);
    }
}
