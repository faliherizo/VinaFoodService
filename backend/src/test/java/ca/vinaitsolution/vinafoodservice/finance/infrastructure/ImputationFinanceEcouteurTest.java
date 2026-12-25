package ca.vinaitsolution.vinafoodservice.finance.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ConsignerImputationEnEchecCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerFaitBudgetaireCommande;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ChargeInterneInscrite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeChargeEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeCreditEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.ReponseFournisseurDonnee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement.ImputationFinanceEcouteur;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.transaction.adaptateur.ImputationIsoleeAdaptateur;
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
 * Imputation des faits de la finance (VF-22, ADR 0160) et contrepassation d'une réponse du fournisseur (VF-97, ADR 0209) : écriture
 * opposée de source {@code REPONSE}, au site livré, datée du jour UTC de l'émission, pour la part refusée seulement ; charge interne
 * dans la devise de tenue ; ajustement dans la devise de la demande ; un échec est consigné pour reprise.
 */
class ImputationFinanceEcouteurTest {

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
    private static final Instant EMISE_LE = Instant.parse("2026-11-30T23:30:00Z");
    private static final Instant REPONDUE_LE = Instant.parse("2026-12-03T14:00:00Z");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID demande = UUID.randomUUID();
    private final UUID site = UUID.randomUUID();
    private final List<ImputerFaitBudgetaireCommande> imputees = new ArrayList<>();
    private final List<ConsignerImputationEnEchecCommande> consignees = new ArrayList<>();
    private final ImputationFinanceEcouteur ecouteur = new ImputationFinanceEcouteur(new ImputationIsoleeAdaptateur(TRANSACTIONS,
            imputees::add, consignees::add, tenant -> "USD"));

    private ReponseFournisseurDonnee reponse(boolean estCredit, String ecart) {
        return new ReponseFournisseurDonnee(locataire, demande, "CR-2026-0007", "PORTAIL_FOURNISSEUR", REPONDUE_LE,
                new ReponseFournisseurDonnee.Ecart(site, estCredit, new BigDecimal(ecart), "USD", EMISE_LE));
    }

    private ImputerFaitBudgetaireCommande contrepassation(String montant) {
        return new ImputerFaitBudgetaireCommande(locataire, new FaitBudgetaire.Ecritures(SourceEcriture.REPONSE, demande,
                new FaitBudgetaire.Reference("CR-2026-0007", LocalDate.of(2026, 11, 30), "USD"), List.of(new FaitBudgetaire.Ligne(site,
                NatureEcriture.AJUSTEMENT, new BigDecimal(montant)))));
    }

    @ParameterizedTest
    @CsvSource({"true, 12.00, 12.00", "false, 4.00, -4.00", "true, 4.50, 4.50"})
    void doitContrepasserLaPartRefuseeALaDateDeLEmission(boolean estCredit, String ecart, String montant) {
        // Act
        ecouteur.contrepasser(reponse(estCredit, ecart));

        // Assert
        assertThat(imputees).containsExactly(contrepassation(montant));
        assertThat(consignees).isEmpty();
    }

    @Test
    void doitNeRienContrepasserDUneAcceptationTotale() {
        // Act
        ecouteur.contrepasser(reponse(true, "0.00"));

        // Assert
        assertThat(imputees).isEmpty();
        assertThat(consignees).isEmpty();
    }

    @Test
    void doitConsignerPourRepriseUneContrepassationEnEchec() {
        // Arrange
        ImputationFinanceEcouteur enPanne = new ImputationFinanceEcouteur(new ImputationIsoleeAdaptateur(TRANSACTIONS, commande -> {
            throw new IllegalStateException("panne");
        }, consignees::add, tenant -> "USD"));

        // Act
        enPanne.contrepasser(reponse(true, "12.00"));

        // Assert
        assertThat(consignees).singleElement().satisfies(consignee -> {
            assertThat(consignee.fait()).isEqualTo(contrepassation("12.00").fait());
            assertThat(consignee.code()).isEqualTo("IllegalStateException");
        });
    }

    @Test
    void doitImputerUneChargeInterneDansLaDeviseDeTenue() {
        // Arrange
        UUID transfert = UUID.randomUUID();
        UUID origine = UUID.randomUUID();

        // Act
        ecouteur.imputerChargeInterne(new ChargeInterneInscrite(locataire, transfert, "TR-2026-0001",
                new ChargeInterneInscrite.Sites(site, origine), new BigDecimal("80.00"), EMISE_LE));

        // Assert
        assertThat(imputees).containsExactly(new ImputerFaitBudgetaireCommande(locataire, new FaitBudgetaire.Ecritures(
                SourceEcriture.TRANSFERT, transfert, new FaitBudgetaire.Reference("TR-2026-0001", LocalDate.of(2026, 11, 30), "USD"),
                List.of(new FaitBudgetaire.Ligne(site, NatureEcriture.CHARGE_INTERNE, new BigDecimal("80.00")),
                        new FaitBudgetaire.Ligne(origine, NatureEcriture.CHARGE_INTERNE, new BigDecimal("-80.00"))))));
    }

    @Test
    void doitImputerUneDemandeDeCreditDansSaDevise() {
        // Arrange
        DemandeCreditEmise emise = new DemandeCreditEmise(locataire, demande, "CR-2026-0007",
                new DemandeCreditEmise.Destinataire(UUID.randomUUID(), site), new DemandeCreditEmise.Somme(new BigDecimal("12.00"), "EUR"),
                EMISE_LE);

        // Act
        ecouteur.imputerCredit(emise);

        // Assert
        assertThat(imputees).extracting(commande -> (FaitBudgetaire.Ecritures) commande.fait())
                .extracting(fait -> fait.reference().devise(), fait -> fait.lignes().getFirst().montant())
                .containsExactly(org.assertj.core.groups.Tuple.tuple("EUR", new BigDecimal("-12.00")));
    }

    @Test
    void doitImputerUneDemandeDeChargeDansSaDevise() {
        // Arrange
        DemandeChargeEmise emise = new DemandeChargeEmise(locataire, demande, "CH-2026-0002",
                new DemandeCreditEmise.Destinataire(UUID.randomUUID(), site), new DemandeCreditEmise.Somme(new BigDecimal("5.00"), "EUR"),
                EMISE_LE);

        // Act
        ecouteur.imputerCharge(emise);

        // Assert
        assertThat(imputees).extracting(commande -> (FaitBudgetaire.Ecritures) commande.fait())
                .extracting(fait -> fait.reference().devise(), fait -> fait.lignes().getFirst().montant())
                .containsExactly(org.assertj.core.groups.Tuple.tuple("EUR", new BigDecimal("5.00")));
    }
}
