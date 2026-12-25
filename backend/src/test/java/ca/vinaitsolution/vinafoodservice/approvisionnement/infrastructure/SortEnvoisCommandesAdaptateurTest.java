package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConsignerSortEnvoiCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SortEnvoiVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.publication.adaptateur.SortEnvoisCommandesAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sort des envois consigné à part (VF-92, ADR 0206) : après la validation de la transaction de l'appelant, dans une transaction
 * propre ; un conflit de version est retenté sur la commande relue, au plus trois fois, sans remonter à l'appelant.
 */
class SortEnvoisCommandesAdaptateurTest {

    private static final Instant LE = Instant.parse("2026-12-06T09:00:00Z");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID commande = UUID.randomUUID();
    private final List<ConsignerSortEnvoiCommande> consignees = new ArrayList<>();
    private final TransactionsPropres transactions = new TransactionsPropres();

    @AfterEach
    void fermerLaSynchronisation() {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    private SortEnvoisCommandesAdaptateur adaptateur(int conflits) {
        return new SortEnvoisCommandesAdaptateur(sort -> {
            consignees.add(sort);
            if (consignees.size() <= conflits) {
                throw new ModificationConcurrente(Optional.empty(), LE);
            }
            return true;
        }, transactions);
    }

    @Test
    void doitConsignerLEchecDuCourrielAussitotHorsTransaction() {
        // Act
        adaptateur(0).echec(locataire, new SortEnvoiVue(commande, SortEnvoiVue.COURRIEL, 2, LE));

        // Assert
        assertThat(consignees).containsExactly(new ConsignerSortEnvoiCommande(locataire, new CommandeId(commande), CanalEnvoi.COURRIEL, 2,
                false));
        assertThat(transactions.ouvertes).containsExactly(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Test
    void doitAttendreLaValidationDeLaTransactionDeLAppelant() {
        // Arrange
        TransactionSynchronizationManager.initSynchronization();

        // Act
        adaptateur(0).echec(locataire, new SortEnvoiVue(commande, SortEnvoiVue.COURRIEL, 0, LE));

        // Assert
        assertThat(consignees).isEmpty();
        assertThat(TransactionSynchronizationManager.getSynchronizations()).hasSize(1);
    }

    @Test
    void doitConsignerApresLaValidation() {
        // Arrange
        TransactionSynchronizationManager.initSynchronization();
        adaptateur(0).consigner(new ConsignerSortEnvoiCommande(locataire, new CommandeId(commande), CanalEnvoi.API, 0, true));

        // Act
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);

        // Assert
        assertThat(consignees).hasSize(1);
    }

    @Test
    void doitRetenterUnConflitDeVersionSurLaCommandeRelue() {
        // Act
        adaptateur(2).consigner(new ConsignerSortEnvoiCommande(locataire, new CommandeId(commande), CanalEnvoi.API, 0, false));

        // Assert
        assertThat(consignees).hasSize(3);
        assertThat(transactions.ouvertes).hasSize(3);
    }

    @Test
    void doitLaisserLeSortApresTroisConflitsSansInterrompreLAppelant() {
        // Act
        adaptateur(Integer.MAX_VALUE).consigner(new ConsignerSortEnvoiCommande(locataire, new CommandeId(commande), CanalEnvoi.API, 0,
                false));

        // Assert
        assertThat(consignees).hasSize(3);
    }

    /** Transactions sans base : la propagation demandée est retenue. */
    private static final class TransactionsPropres implements PlatformTransactionManager {

        private final List<Integer> ouvertes = new ArrayList<>();

        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            ouvertes.add(definition.getPropagationBehavior());
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            // Rien à valider.
        }

        @Override
        public void rollback(TransactionStatus status) {
            // Rien à annuler.
        }
    }
}
