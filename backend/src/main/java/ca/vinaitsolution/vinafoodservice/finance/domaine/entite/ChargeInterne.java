package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TypeChargeInterneId;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Charge interne au site bénéficiaire d'un transfert reçu (EF-54 ; MCD : {@code MOUVEMENT ||--o| CHARGE_INTERNE}) : la valeur de ce
 * qui a été reçu, au coût de l'expédition, classée par le type de charge interne du tenant. Inscrite une fois, en ajout seul ; son
 * imputation à un budget viendra avec les budgets (VF-22).
 */
public record ChargeInterne(ChargeInterneId id, LocataireId locataire, TransfertId transfert, Imputation imputation, BigDecimal montant,
                            Acte inscrite) {

    /** Site qui porte la charge, site d'origine et type de charge interne. */
    public record Imputation(SiteId site, SiteId origine, TypeChargeInterneId type) {

        public Imputation {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(origine, "origine");
            Objects.requireNonNull(type, "type");
        }
    }

    public ChargeInterne {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(transfert, "transfert");
        Objects.requireNonNull(imputation, "imputation");
        Objects.requireNonNull(montant, "montant");
        Objects.requireNonNull(inscrite, "inscrite");
        if (montant.signum() < 0) {
            throw new IllegalArgumentException("une charge interne n'est jamais négative");
        }
    }
}
