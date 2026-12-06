package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur.ImputationIsoleeAdaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Imputation budgétaire dans sa propre transaction : validée si elle réussit, annulée et contenue si elle échoue (ADR 0160). */
class ImputationIsoleeAdaptateurTest {

    private final List<String> journal = new ArrayList<>();
    private final ImputationIsoleeAdaptateur adaptateur = new ImputationIsoleeAdaptateur(new PlatformTransactionManager() {
        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            journal.add("ouverte " + definition.getPropagationBehavior());
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            journal.add("validée");
        }

        @Override
        public void rollback(TransactionStatus status) {
            journal.add("annulée");
        }
    });
    private final EvenementDomaine evenement = () -> new LocataireId(UUID.randomUUID());

    @Test
    void doitValiderLImputationDansUneNouvelleTransaction() {
        // Act
        adaptateur.executer(evenement, () -> journal.add("imputée"));

        // Assert
        assertThat(journal).containsExactly("ouverte " + TransactionDefinition.PROPAGATION_REQUIRES_NEW, "imputée", "validée");
    }

    @Test
    void doitAnnulerEtContenirLImputationEnEchec() {
        // Act
        adaptateur.executer(evenement, () -> {
            throw new IllegalStateException("panne");
        });

        // Assert
        assertThat(journal).containsExactly("ouverte " + TransactionDefinition.PROPAGATION_REQUIRES_NEW, "annulée");
    }
}
