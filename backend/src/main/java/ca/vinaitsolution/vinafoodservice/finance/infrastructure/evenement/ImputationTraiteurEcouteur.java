package ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur.ImputationIsoleeAdaptateur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.ServiceTraiteurChiffre;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

/**
 * Imputation budgétaire d'un service de traiteur servi (VF-48, EF-51, EF-57 ; ADR 0176) : son coût de revient est porté au site qui
 * l'a servi, au réalisé ({@code CHARGE_INTERNE}) ou à l'engagé ({@code ENGAGEMENT}) selon la catégorie du tenant, source
 * {@code TRAITEUR}, à la date du service. Hors de la transaction qui publie, idempotent ; un échec est consigné pour reprise (VF-41,
 * ADR 0169). La devise est celle de tenue, appliquée à l'inscription (ADR 0172).
 */
@Component
public class ImputationTraiteurEcouteur {

    /** Catégorie qui porte le coût à l'engagé ; toute autre publiée ({@code CONSOMMATION}) le porte au réalisé. */
    static final String ENGAGEMENT = "ENGAGEMENT";

    private final ImputationIsoleeAdaptateur transaction;

    public ImputationTraiteurEcouteur(ImputationIsoleeAdaptateur transaction) {
        this.transaction = transaction;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void imputer(ServiceTraiteurChiffre evenement) {
        ServiceTraiteurChiffre.Imputation imputation = evenement.imputation();
        NatureEcriture nature = ENGAGEMENT.equals(imputation.categorie()) ? NatureEcriture.ENGAGEMENT : NatureEcriture.CHARGE_INTERNE;
        transaction.executer(evenement, new FaitBudgetaire.Ecritures(SourceEcriture.TRAITEUR, evenement.demandeId(),
                new FaitBudgetaire.Reference(imputation.reference(), LocalDate.ofInstant(imputation.le(), ZoneOffset.UTC),
                        Devise.CAD.code()), List.of(new FaitBudgetaire.Ligne(evenement.siteId(), nature, imputation.montant()))));
    }
}
