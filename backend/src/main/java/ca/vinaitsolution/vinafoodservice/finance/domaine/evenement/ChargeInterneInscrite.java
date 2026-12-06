package ca.vinaitsolution.vinafoodservice.finance.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Une charge interne a été inscrite au site bénéficiaire d'un transfert reçu (EF-54 ; ADR 0135, 0160) : publiée dans la transaction de
 * la réception pour l'imputation budgétaire (VF-22), qui l'impute hors de cette transaction. Types neutres (JDK et commun).
 */
public record ChargeInterneInscrite(LocataireId locataire, UUID transfert, String numero, Sites sites, BigDecimal montant, Instant le)
        implements EvenementDomaine {

    /** Site qui porte la charge et site d'origine, crédité d'autant. */
    public record Sites(UUID beneficiaire, UUID origine) {

        public Sites {
            Objects.requireNonNull(beneficiaire, "beneficiaire");
            Objects.requireNonNull(origine, "origine");
        }
    }

    public ChargeInterneInscrite {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(transfert, "transfert");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(sites, "sites");
        Objects.requireNonNull(montant, "montant");
        Objects.requireNonNull(le, "le");
    }
}
