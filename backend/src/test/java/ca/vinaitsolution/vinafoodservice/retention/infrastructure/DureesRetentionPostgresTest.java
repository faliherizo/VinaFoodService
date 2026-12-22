package ca.vinaitsolution.vinafoodservice.retention.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.DureesRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DureesRetentionRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static ca.vinaitsolution.vinafoodservice.support.DeuxTransactions.simultanees;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * Politique de conservation contre PostgreSQL réel (VF-74), jouée avant et après la réécriture en HQL de la création de la ligne du
 * tenant : archivages relus, autre tenant intact, deux premières définitions simultanées, nombre de requêtes. La création passait
 * déjà par Hibernate (requête native) : les nombres sont exacts avant comme après.
 */
class DureesRetentionPostgresTest extends IntegrationPostgres {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final LocataireId autre = new LocataireId(UUID.randomUUID());

    @Autowired
    private DureesRetentionRepository politiques;

    @Autowired
    private TransactionTemplate transaction;

    @Autowired
    private EntityManagerFactory fabriqueEntites;

    private Statistics mesures;

    @BeforeEach
    void mesurerLesRequetes() {
        mesures = fabriqueEntites.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
    }

    @AfterEach
    void arreterLaMesure() {
        mesures.setStatisticsEnabled(false);
    }

    @Test
    void doitRelireLesDureesDArchivage() {
        // Arrange
        politiques.enregistrer(new DureesRetention(locataire, Map.of(CategorieRetention.NOTIFICATIONS, 90),
                Map.of(CategorieRetention.NOTIFICATIONS, 365)));

        // Act
        DureesRetention relue = politiques.charger(locataire);

        // Assert
        assertThat(relue.archivages()).isEqualTo(Map.of(CategorieRetention.NOTIFICATIONS, 365));
    }

    @Test
    void doitCreerUneSeuleLigneAuPremierEnregistrement() {
        // Arrange
        DureesRetention politique = new DureesRetention(locataire, Map.of(CategorieRetention.NOTIFICATIONS, 90));

        // Act
        politiques.enregistrer(politique);

        // Assert
        assertThat(lignes(locataire)).isOne();
    }

    @Test
    void doitLaisserIntacteLaPolitiqueDUnAutreTenant() {
        // Arrange
        politiques.enregistrer(new DureesRetention(autre, Map.of(CategorieRetention.NOTIFICATIONS, 30)));

        // Act
        politiques.enregistrer(new DureesRetention(locataire, Map.of(CategorieRetention.NOTIFICATIONS, 90)));

        // Assert
        assertThat(durees(autre)).isEqualTo("{\"NOTIFICATIONS\": 30}");
    }

    @Test
    void doitAccepterDeuxPremieresDefinitionsSimultaneesEtRetenirLaSeconde() {
        // Arrange
        DureesRetention premiere = new DureesRetention(locataire, Map.of(CategorieRetention.NOTIFICATIONS, 90));
        DureesRetention seconde = new DureesRetention(locataire, Map.of(CategorieRetention.NOTIFICATIONS, 30));

        // Act
        CompletableFuture<Void> attente = simultanees(transaction, () -> politiques.enregistrer(premiere), () -> {
            politiques.enregistrer(seconde);
            return null;
        });

        // Assert
        assertThat(attente).succeedsWithin(Duration.ofSeconds(60));
        assertThat(durees(locataire)).isEqualTo("{\"NOTIFICATIONS\": 30}");
    }

    @Test
    void doitChargerLaPolitiqueEnUneRequete() {
        // Arrange
        politiques.enregistrer(new DureesRetention(locataire, Map.of(CategorieRetention.NOTIFICATIONS, 90)));
        mesures.clear();

        // Act
        politiques.charger(locataire);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(1);
    }

    @Test
    void doitEnregistrerLaPolitiqueEnTroisRequetes() {
        // Arrange
        DureesRetention politique = new DureesRetention(locataire, Map.of(CategorieRetention.NOTIFICATIONS, 90));
        mesures.clear();

        // Act
        politiques.enregistrer(politique);

        // Assert
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(3);
    }

    private static long lignes(LocataireId tenant) {
        return proprietaire().sql("SELECT count(*) FROM retention.politique WHERE locataire_id = :l").param("l", tenant.valeur())
                .query(Long.class).single();
    }

    private static String durees(LocataireId tenant) {
        return proprietaire().sql("SELECT durees::text FROM retention.politique WHERE locataire_id = :l").param("l", tenant.valeur())
                .query(String.class).single();
    }
}
