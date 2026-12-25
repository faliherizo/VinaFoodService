package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ConsignerImputationEnEchecCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerFaitBudgetaireCommande;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement.ImputationTraiteurEcouteur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur.ImputationIsoleeAdaptateur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.ServiceTraiteurChiffre;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Imputation d'un service de traiteur servi (VF-48, ADR 0176) : une écriture au site, source {@code TRAITEUR}, nature selon la
 * catégorie du tenant, référence de la demande, jour UTC du service, devise de tenue du tenant (ADR 0209) ; un échec est consigné
 * pour reprise.
 */
class ImputationTraiteurEcouteurTest {

    private static final PlatformTransactionManager TRANSACTIONS = new PlatformTransactionManager() {
        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
            // Doublure : rien à valider.
        }

        @Override
        public void rollback(TransactionStatus status) {
            // Doublure : rien à annuler.
        }
    };

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID demande = UUID.randomUUID();
    private final UUID site = UUID.randomUUID();
    private final List<ImputerFaitBudgetaireCommande> imputees = new ArrayList<>();
    private final List<ConsignerImputationEnEchecCommande> consignees = new ArrayList<>();

    @ParameterizedTest
    @CsvSource({"CONSOMMATION, CHARGE_INTERNE", "ENGAGEMENT, ENGAGEMENT"})
    void doitImputerLeCoutAuSiteSelonLaCategorieDuTenant(String categorie, NatureEcriture nature) {
        // Arrange
        ImputationTraiteurEcouteur ecouteur = new ImputationTraiteurEcouteur(new ImputationIsoleeAdaptateur(TRANSACTIONS, imputees::add,
                consignees::add, tenant -> "USD"));

        // Act
        ecouteur.imputer(evenement(categorie));

        // Assert
        assertThat(imputees).containsExactly(new ImputerFaitBudgetaireCommande(locataire, new FaitBudgetaire.Ecritures(
                SourceEcriture.TRAITEUR, demande, new FaitBudgetaire.Reference("TRAITEUR-ABCDEF12", LocalDate.of(2027, 3, 1), "USD"),
                List.of(new FaitBudgetaire.Ligne(site, nature, new BigDecimal("71.26"))))));
        assertThat(consignees).isEmpty();
    }

    @Test
    void doitConsignerPourRepriseUneImputationEnEchec() {
        // Arrange
        ImputationTraiteurEcouteur ecouteur = new ImputationTraiteurEcouteur(new ImputationIsoleeAdaptateur(TRANSACTIONS, commande -> {
            throw new IllegalStateException("panne");
        }, consignees::add, tenant -> "CAD"));

        // Act
        ecouteur.imputer(evenement("CONSOMMATION"));

        // Assert
        assertThat(consignees).singleElement().satisfies(consignee -> {
            assertThat(consignee.fait().source()).isEqualTo(SourceEcriture.TRAITEUR);
            assertThat(consignee.fait().fait()).isEqualTo(demande);
            assertThat(consignee.code()).isEqualTo("IllegalStateException");
        });
    }

    private ServiceTraiteurChiffre evenement(String categorie) {
        return new ServiceTraiteurChiffre(locataire, demande, site, new ServiceTraiteurChiffre.Imputation(categorie,
                new BigDecimal("71.26"), "TRAITEUR-ABCDEF12", Instant.parse("2027-03-01T23:30:00Z")));
    }
}
