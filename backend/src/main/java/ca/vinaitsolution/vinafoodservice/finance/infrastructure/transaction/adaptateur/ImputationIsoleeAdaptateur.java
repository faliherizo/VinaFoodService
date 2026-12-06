package ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Transaction propre d'une imputation budgétaire (ADR 0160) : l'abonné s'exécute après la validation de la transaction qui a publié
 * l'événement, dans une nouvelle transaction ({@code REQUIRES_NEW}) — la transaction d'origine, close, ne peut plus rien valider.
 * Un échec ne remonte pas à la requête, déjà validée : il est journalisé (type d'événement et tenant, aucun renseignement personnel)
 * et réparé par le fait suivant de la même commande, l'imputation recalculant ses cibles.
 */
@Component
public class ImputationIsoleeAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(ImputationIsoleeAdaptateur.class);

    private final TransactionTemplate transaction;

    public ImputationIsoleeAdaptateur(PlatformTransactionManager gestionnaire) {
        this.transaction = new TransactionTemplate(gestionnaire);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void executer(EvenementDomaine evenement, Runnable imputation) {
        try {
            transaction.executeWithoutResult(statut -> imputation.run());
        } catch (RuntimeException echec) {
            JOURNAL.warn("Imputation budgétaire en échec : événement {} du tenant {} ({})", evenement.getClass().getSimpleName(),
                    evenement.locataire().valeur(), echec.getClass().getSimpleName());
        }
    }
}
