package ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.InscrireEcrituresCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire.InscrireEcrituresGestionnaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ChargeInterneInscrite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeChargeEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeCreditEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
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
 * créditée au site d'origine ; une demande de crédit émise réduit le réalisé du site livré, une demande de charge l'augmente. Hors de
 * la transaction qui publie, idempotent.
 */
@Component
public class ImputationFinanceEcouteur {

    private final InscrireEcrituresGestionnaire inscription;
    private final ImputationIsoleeAdaptateur transaction;

    public ImputationFinanceEcouteur(InscrireEcrituresGestionnaire inscription, ImputationIsoleeAdaptateur transaction) {
        this.inscription = inscription;
        this.transaction = transaction;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void imputerChargeInterne(ChargeInterneInscrite evenement) {
        InscrireEcrituresCommande.Fait fait = new InscrireEcrituresCommande.Fait(SourceEcriture.TRANSFERT, evenement.transfert(),
                evenement.numero(), jour(evenement.le()), Devise.CAD.code());
        transaction.executer(evenement, () -> inscription.traiter(new InscrireEcrituresCommande(evenement.locataire(), fait, List.of(
                new InscrireEcrituresCommande.Ligne(evenement.sites().beneficiaire(), NatureEcriture.CHARGE_INTERNE, evenement.montant()),
                new InscrireEcrituresCommande.Ligne(evenement.sites().origine(), NatureEcriture.CHARGE_INTERNE,
                        evenement.montant().negate())))));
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

    /** Demande émise : identifiant, numéro, destinataire et somme. */
    private record Ajustement(UUID demande, String numero, DemandeCreditEmise.Destinataire destinataire, DemandeCreditEmise.Somme somme) {
    }

    /** Un crédit réduit le réalisé et le solde à payer du site livré ; une charge les augmente. */
    private void ajuster(EvenementDomaine evenement, Ajustement ajustement, Instant emiseLe, boolean estCredit) {
        InscrireEcrituresCommande.Fait fait = new InscrireEcrituresCommande.Fait(SourceEcriture.DEMANDE, ajustement.demande(),
                ajustement.numero(), jour(emiseLe), ajustement.somme().devise());
        BigDecimal montant = estCredit ? ajustement.somme().montant().negate() : ajustement.somme().montant();
        transaction.executer(evenement, () -> inscription.traiter(new InscrireEcrituresCommande(evenement.locataire(), fait, List.of(
                new InscrireEcrituresCommande.Ligne(ajustement.destinataire().site(), NatureEcriture.AJUSTEMENT, montant)))));
    }

    /** Jour d'effet d'un fait horodaté, en UTC comme le reste du module. */
    private static LocalDate jour(Instant instant) {
        return LocalDate.ofInstant(instant, ZoneOffset.UTC);
    }
}
