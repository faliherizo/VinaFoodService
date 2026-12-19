package ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ConsignerImputationEnEchecCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerFaitBudgetaireCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ImputationIsolee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Transaction propre d'une imputation budgétaire (ADR 0160) : l'abonné s'exécute après la validation de la transaction qui a publié
 * l'événement, dans une nouvelle transaction ({@code REQUIRES_NEW}) — la transaction d'origine, close, ne peut plus rien valider.
 * Un échec ne remonte pas à la requête, déjà validée : il est consigné dans la file de reprise, qui le rejoue (VF-41, ADR 0169), et
 * journalisé (type d'événement, tenant et type d'exception, aucun renseignement personnel).
 */
public class ImputationIsoleeAdaptateur implements ImputationIsolee {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ImputationIsoleeAdaptateur.class);

    private final TransactionTemplate transaction;
    private final Consumer<ImputerFaitBudgetaireCommande> imputation;
    private final Consumer<ConsignerImputationEnEchecCommande> consignation;

    public ImputationIsoleeAdaptateur(PlatformTransactionManager gestionnaire, Consumer<ImputerFaitBudgetaireCommande> imputation,
                                      Consumer<ConsignerImputationEnEchecCommande> consignation) {
        this.transaction = new TransactionTemplate(gestionnaire);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.imputation = Objects.requireNonNull(imputation, "imputation");
        this.consignation = Objects.requireNonNull(consignation, "consignation");
    }

    @Override
    public void imputer(ImputerFaitBudgetaireCommande commande) {
        transaction.executeWithoutResult(statut -> imputation.accept(commande));
    }

    /** Imputation d'un fait publié par {@code evenement} ; en échec, consignée pour reprise. */
    public void executer(EvenementDomaine evenement, FaitBudgetaire fait) {
        try {
            imputer(new ImputerFaitBudgetaireCommande(evenement.locataire(), fait));
        } catch (RuntimeException echec) {
            JOURNAL.warn("Imputation budgétaire en échec, consignée pour reprise : événement {} du tenant {} ({})",
                    evenement.getClass().getSimpleName(), evenement.locataire().valeur(), echec.getClass().getSimpleName());
            consigner(evenement, fait, echec);
        }
    }

    private void consigner(EvenementDomaine evenement, FaitBudgetaire fait, RuntimeException echec) {
        try {
            transaction.executeWithoutResult(statut -> consignation.accept(new ConsignerImputationEnEchecCommande(evenement.locataire(),
                    fait, echec.getClass().getSimpleName())));
        } catch (RuntimeException indisponible) {
            JOURNAL.error("Imputation budgétaire non consignée : événement {} du tenant {} ({})", evenement.getClass().getSimpleName(),
                    evenement.locataire().valeur(), indisponible.getClass().getSimpleName());
        }
    }
}
