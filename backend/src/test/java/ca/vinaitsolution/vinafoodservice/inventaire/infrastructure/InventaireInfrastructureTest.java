package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.StocksTheoriques;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockTheoriqueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.InventaireOccupe;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Valorisation;
import ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.adaptateur.SerialisationInventaireAdaptateur;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Duration;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Garanties de la base : journal en ajout seul, prise terminée immuable, écritures d'un site sérialisées, lecture publiée bornée. */
class InventaireInfrastructureTest extends IntegrationPostgres {

    @Autowired
    private PlatformTransactionManager transactions;
    @Autowired
    private JdbcClient jdbc;
    @Autowired
    private PorteeLocataire portee;
    @Autowired
    private DataSource source;
    @Autowired
    private MouvementRepository mouvements;
    @Autowired
    private StocksTheoriques stocks;

    @Test
    void doitNAccorderAuRoleApplicatifQueLaLectureEtLAjoutDesMouvements() {
        // Act
        List<String> privileges = proprietaire().sql("SELECT privilege_type FROM information_schema.role_table_grants "
                        + "WHERE table_schema = 'inventaire' AND table_name = 'mouvement' AND grantee = :role")
                .param("role", ROLE_APPLICATION).query(String.class).list();

        // Assert
        assertThat(privileges).containsExactlyInAnyOrder("SELECT", "INSERT");
    }

    @Test
    void doitRefuserDeModifierUnePriseTermineeOuSesLignesSaufALaDestructionDuTenant() throws Exception {
        // Arrange
        UUID locataire = UUID.randomUUID();
        UUID prise = UUID.randomUUID();
        proprietaire().sql("INSERT INTO inventaire.prise (locataire_id, id, site_id, periodicite_id, etat, commencee_par, commencee_le, "
                + "terminee_le) VALUES (:t, :p, :t, :t, 'TERMINEE', 'essai', now(), now())").param("t", locataire).param("p", prise).update();
        proprietaire().sql("INSERT INTO inventaire.ligne_comptage (locataire_id, prise_id, denree_id) VALUES (:t, :p, :t)")
                .param("t", locataire).param("p", prise).update();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("UPDATE inventaire.prise SET etat = 'EN_COURS', terminee_le = NULL WHERE id = :p")
                .param("p", prise).update()).hasMessageContaining("une prise terminée est immuable");
        assertThatThrownBy(() -> proprietaire().sql("UPDATE inventaire.ligne_comptage SET quantite = 1 WHERE prise_id = :p")
                .param("p", prise).update()).hasMessageContaining("immuables");
        assertThatThrownBy(() -> proprietaire().sql("DELETE FROM inventaire.ligne_comptage WHERE prise_id = :p").param("p", prise).update())
                .hasMessageContaining("immuables");
        try (Connection plateforme = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement destruction = plateforme.createStatement()) {
            destruction.execute("SELECT set_config('app.portee', 'plateforme', false)");
            assertThat(destruction.executeUpdate("DELETE FROM inventaire.ligne_comptage WHERE prise_id = '" + prise + "'")).isEqualTo(1);
            assertThat(destruction.executeUpdate("DELETE FROM inventaire.prise WHERE id = '" + prise + "'")).isEqualTo(1);
        }
    }

    @Test
    void doitRefuserLEcritureQuandLeSiteResteVerrouilleAuDelaDeLAttente() throws Exception {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        SiteId site = InventaireFabrique.site();
        SerialisationInventaireAdaptateur serialisation = new SerialisationInventaireAdaptateur(new TransactionTemplate(transactions), jdbc,
                portee, Duration.ofMillis(50));
        try (Connection detenteur = source.getConnection()) {
            detenteur.setAutoCommit(false);
            try (PreparedStatement verrou = detenteur.prepareStatement("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))")) {
                verrou.setString(1, "inventaire:" + locataire.valeur() + ":" + site.valeur());
                verrou.execute();
            }

            // Act & Assert
            assertThatThrownBy(() -> serialisation.sousVerrou(locataire, site, () -> "écrit")).isInstanceOf(InventaireOccupe.class);
            detenteur.rollback();
        }
        assertThat(serialisation.sousVerrou(locataire, site, () -> "écrit")).isEqualTo("écrit");
    }

    @Test
    void doitExigerUneAttenteDAuMoinsUneMilliseconde() {
        // Arrange
        TransactionTemplate transaction = new TransactionTemplate(transactions);

        // Act & Assert
        assertThatThrownBy(() -> new SerialisationInventaireAdaptateur(transaction, jdbc, portee, Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitPublierLeStockTheoriqueDesDenreesDemandees() {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        SiteId site = InventaireFabrique.site();
        DenreeId farine = InventaireFabrique.denree();
        mouvements.ajouter(InventaireFabrique.mouvement(locataire, site, InventaireFabrique.entree(farine, "12.5", "2"),
                new Valorisation(q("2"), q("25"))));

        // Act
        List<StockTheoriqueVue> lus = stocks.stocks(locataire, site.valeur().toString(), Set.of(farine.valeur(), UUID.randomUUID()));
        List<StockTheoriqueVue> aucun = stocks.stocks(locataire, site.valeur().toString(), Set.of());

        // Assert
        assertThat(lus).singleElement().satisfies(stock -> {
            assertThat(stock.denreeId()).isEqualTo(farine.valeur());
            assertThat(stock.quantite()).isEqualByComparingTo("12.5");
        });
        assertThat(aucun).isEmpty();
    }

    @Test
    void doitBornerLaLecturePublieeA6000Denrees() {
        // Arrange
        Set<UUID> trop = IntStream.rangeClosed(0, StocksTheoriques.DENREES_MAX).mapToObj(rang -> UUID.randomUUID())
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatThrownBy(() -> stocks.stocks(InventaireFabrique.locataire(), UUID.randomUUID().toString(), trop))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
