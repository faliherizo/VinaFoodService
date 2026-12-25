package ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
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
import java.util.function.Function;

/**
 * Transaction propre d'une imputation budgétaire (ADR 0160) : l'abonné s'exécute après la validation de la transaction qui a publié
 * l'événement, dans une nouvelle transaction ({@code REQUIRES_NEW}) — la transaction d'origine, close, ne peut plus rien valider.
 * Un échec ne remonte pas à la requête, déjà validée : il est consigné dans la file de reprise, qui le rejoue (VF-41, ADR 0169), et
 * journalisé (type d'événement, tenant et type d'exception, aucun renseignement personnel). Un fait exprimé dans la devise de tenue
 * (charge interne, service de traiteur) la reçoit ici, lue au moment de l'imputation (ADR 0209).
 */
public class ImputationIsoleeAdaptateur implements ImputationIsolee {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ImputationIsoleeAdaptateur.class);

    private final TransactionTemplate transaction;
    private final Consumer<ImputerFaitBudgetaireCommande> imputation;
    private final Consumer<ConsignerImputationEnEchecCommande> consignation;
    private final Function<LocataireId, String> tenue;

    public ImputationIsoleeAdaptateur(PlatformTransactionManager gestionnaire, Consumer<ImputerFaitBudgetaireCommande> imputation,
                                      Consumer<ConsignerImputationEnEchecCommande> consignation, Function<LocataireId, String> tenue) {
        this.transaction = new TransactionTemplate(gestionnaire);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.imputation = Objects.requireNonNull(imputation, "imputation");
        this.consignation = Objects.requireNonNull(consignation, "consignation");
        this.tenue = Objects.requireNonNull(tenue, "tenue");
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

    /**
     * Imputation d'un fait dont les montants sont dans la devise de tenue du tenant, qui lui est passée ; si elle ne peut être lue, rien
     * ne peut être consigné non plus : l'échec est journalisé, comme une consignation impossible.
     */
    public void executerEnDeviseDeTenue(EvenementDomaine evenement, Function<String, FaitBudgetaire> fait) {
        String devise;
        try {
            devise = tenue.apply(evenement.locataire());
        } catch (RuntimeException indisponible) {
            JOURNAL.error("Imputation budgétaire non consignée, devise de tenue illisible : événement {} du tenant {} ({})",
                    evenement.getClass().getSimpleName(), evenement.locataire().valeur(), indisponible.getClass().getSimpleName());
            return;
        }
        executer(evenement, fait.apply(devise));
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
