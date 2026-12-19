package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerFaitBudgetaireCommande;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur.ImputationIsoleeAdaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Imputation budgétaire dans sa propre transaction (ADR 0160) : validée si elle réussit ; annulée, contenue et consignée pour reprise
 * dans une transaction distincte si elle échoue (VF-41, ADR 0169) ; une consignation impossible reste contenue.
 */
class ImputationIsoleeAdaptateurTest {

    private static final String NOUVELLE = "ouverte " + TransactionDefinition.PROPAGATION_REQUIRES_NEW;

    private final List<String> journal = new ArrayList<>();
    private final PlatformTransactionManager transactions = new PlatformTransactionManager() {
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
    };
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final EvenementDomaine evenement = () -> locataire;
    private final FaitBudgetaire fait = new FaitBudgetaire.Achat(UUID.randomUUID(), SourceEcriture.COMMANDE, UUID.randomUUID(),
            Optional.empty());

    @Test
    void doitValiderLImputationDansUneNouvelleTransaction() {
        // Arrange
        List<ImputerFaitBudgetaireCommande> imputees = new ArrayList<>();
        ImputationIsoleeAdaptateur adaptateur = new ImputationIsoleeAdaptateur(transactions, commande -> {
            imputees.add(commande);
            journal.add("imputée");
        }, consignee -> journal.add("consignée"));

        // Act
        adaptateur.executer(evenement, fait);

        // Assert
        assertThat(journal).containsExactly(NOUVELLE, "imputée", "validée");
        assertThat(imputees).containsExactly(new ImputerFaitBudgetaireCommande(locataire, fait));
    }

    @Test
    void doitAnnulerContenirEtConsignerLImputationEnEchec() {
        // Arrange
        List<String> codes = new ArrayList<>();
        ImputationIsoleeAdaptateur adaptateur = new ImputationIsoleeAdaptateur(transactions, commande -> {
            throw new IllegalStateException("panne");
        }, consignee -> {
            codes.add(consignee.code());
            assertThat(consignee.fait()).isEqualTo(fait);
            assertThat(consignee.locataire()).isEqualTo(locataire);
            journal.add("consignée");
        });

        // Act
        adaptateur.executer(evenement, fait);

        // Assert
        assertThat(journal).containsExactly(NOUVELLE, "annulée", NOUVELLE, "consignée", "validée");
        assertThat(codes).containsExactly("IllegalStateException");
    }

    @Test
    void doitContenirUneConsignationImpossible() {
        // Arrange
        ImputationIsoleeAdaptateur adaptateur = new ImputationIsoleeAdaptateur(transactions, commande -> {
            throw new IllegalStateException("panne");
        }, consignee -> {
            throw new IllegalArgumentException("base indisponible");
        });

        // Act
        adaptateur.executer(evenement, fait);

        // Assert
        assertThat(journal).containsExactly(NOUVELLE, "annulée", NOUVELLE, "annulée");
    }

    @Test
    void doitFaireRemonterLEchecDUneImputationRejouee() {
        // Arrange
        ImputationIsoleeAdaptateur adaptateur = new ImputationIsoleeAdaptateur(transactions, commande -> {
            throw new IllegalStateException("panne");
        }, consignee -> journal.add("consignée"));

        ImputerFaitBudgetaireCommande commande = new ImputerFaitBudgetaireCommande(locataire, fait);

        // Act
        Throwable echec = catchThrowable(() -> adaptateur.imputer(commande));

        // Assert
        assertThat(echec).isInstanceOf(IllegalStateException.class);
        assertThat(journal).containsExactly(NOUVELLE, "annulée");
    }
}
