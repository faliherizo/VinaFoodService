package ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ChargeInterneInscrite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeChargeEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeCreditEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ReponseFournisseurDonnee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur.ImputationIsoleeAdaptateur;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

/**
 * Imputation budgétaire des faits de la finance (VF-22, EF-51, EF-54 ; ADR 0160) : une charge interne est portée au site bénéficiaire et
 * créditée au site d'origine, dans la devise de tenue ; une demande de crédit émise réduit le réalisé du site livré, une demande de
 * charge l'augmente, dans la devise de la demande. La réponse du fournisseur contrepasse la part refusée (EF-40 ; ADR 0209) : écriture
 * opposée, source {@code REPONSE}, datée du jour de l'émission. Hors de la transaction qui publie, idempotent ; un échec est consigné
 * pour reprise (VF-41, ADR 0169).
 */
@Component
public class ImputationFinanceEcouteur {

    private final ImputationIsoleeAdaptateur transaction;

    public ImputationFinanceEcouteur(ImputationIsoleeAdaptateur transaction) {
        this.transaction = transaction;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void imputerChargeInterne(ChargeInterneInscrite evenement) {
        transaction.executerEnDeviseDeTenue(evenement, devise -> new FaitBudgetaire.Ecritures(SourceEcriture.TRANSFERT,
                evenement.transfert(), new FaitBudgetaire.Reference(evenement.numero(), jour(evenement.le()), devise), List.of(
                new FaitBudgetaire.Ligne(evenement.sites().beneficiaire(), NatureEcriture.CHARGE_INTERNE, evenement.montant()),
                new FaitBudgetaire.Ligne(evenement.sites().origine(), NatureEcriture.CHARGE_INTERNE, evenement.montant().negate()))));
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void imputerCredit(DemandeCreditEmise evenement) {
        ajuster(evenement, new Ajustement(evenement.demande(), evenement.numero(), evenement.destinataire(), evenement.somme()),
                evenement.emiseLe(), true);
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void imputerCharge(DemandeChargeEmise evenement) {
        ajuster(evenement, new Ajustement(evenement.demande(), evenement.numero(), evenement.destinataire(), evenement.somme()),
                evenement.emiseLe(), false);
    }

    /**
     * Part refusée d'une demande (refus, ou écart d'une acceptation partielle) : l'opposé de l'imputation d'émission, au site livré, à
     * la date de l'émission ; rien pour une acceptation totale.
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void contrepasser(ReponseFournisseurDonnee evenement) {
        ReponseFournisseurDonnee.Ecart ecart = evenement.ecart();
        if (ecart.montant().signum() == 0) {
            return;
        }
        BigDecimal montant = ecart.estCredit() ? ecart.montant() : ecart.montant().negate();
        transaction.executer(evenement, new FaitBudgetaire.Ecritures(SourceEcriture.REPONSE, evenement.demande(),
                new FaitBudgetaire.Reference(evenement.numero(), jour(ecart.emiseLe()), ecart.devise()), List.of(
                new FaitBudgetaire.Ligne(ecart.site(), NatureEcriture.AJUSTEMENT, montant))));
    }

    /** Demande émise : identifiant, numéro, destinataire et somme. */
    private record Ajustement(UUID demande, String numero, DemandeCreditEmise.Destinataire destinataire, DemandeCreditEmise.Somme somme) {
    }

    /** Un crédit réduit le réalisé et le solde à payer du site livré ; une charge les augmente. */
    private void ajuster(EvenementDomaine evenement, Ajustement ajustement, Instant emiseLe, boolean estCredit) {
        BigDecimal montant = estCredit ? ajustement.somme().montant().negate() : ajustement.somme().montant();
        transaction.executer(evenement, new FaitBudgetaire.Ecritures(SourceEcriture.DEMANDE, ajustement.demande(),
                new FaitBudgetaire.Reference(ajustement.numero(), jour(emiseLe), ajustement.somme().devise()), List.of(
                new FaitBudgetaire.Ligne(ajustement.destinataire().site(), NatureEcriture.AJUSTEMENT, montant))));
    }

    /** Jour d'effet d'un fait horodaté, en UTC comme le reste du module. */
    private static LocalDate jour(Instant instant) {
        return LocalDate.ofInstant(instant, ZoneOffset.UTC);
    }
}
