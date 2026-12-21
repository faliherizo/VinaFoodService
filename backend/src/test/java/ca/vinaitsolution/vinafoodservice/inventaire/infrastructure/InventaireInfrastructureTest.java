package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.dialecte.postgresql.adaptateur.VerrouTransactionnelPostgresqlAdaptateur;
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
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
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
    private VerrouTransactionnel verrous;

    @Autowired
    private PorteeLocataire portee;
    @Autowired
    private DataSource source;
    @Autowired
    private MouvementRepository mouvements;
    @Autowired
    private StocksTheoriques stocks;
    private Connection detenteur;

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
    void doitRefuserDeRouvrirUnePriseTerminee() {
        // Arrange
        UUID prise = priseTermineeAvecUneLigne();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("UPDATE inventaire.prise SET etat = 'EN_COURS', terminee_le = NULL WHERE id = :p")
                .param("p", prise).update()).hasMessageContaining("une prise terminée est immuable");
    }

    @Test
    void doitRefuserDeModifierUneLigneDUnePriseTerminee() {
        // Arrange
        UUID prise = priseTermineeAvecUneLigne();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("UPDATE inventaire.ligne_comptage SET quantite = 1 WHERE prise_id = :p")
                .param("p", prise).update()).hasMessageContaining("immuables");
    }

    @Test
    void doitRefuserDeSupprimerUneLigneDUnePriseTerminee() {
        // Arrange
        UUID prise = priseTermineeAvecUneLigne();

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("DELETE FROM inventaire.ligne_comptage WHERE prise_id = :p").param("p", prise).update())
                .hasMessageContaining("immuables");
    }

    @Test
    void doitPermettreLaDestructionDUnePriseTermineeALaDestructionDuTenant() throws Exception {
        // Arrange
        UUID prise = priseTermineeAvecUneLigne();

        // Act
        List<Integer> supprimees = detruireEnPorteePlateforme(prise);

        // Assert
        assertThat(supprimees).containsExactly(1, 1);
    }
    @Test
    void doitRefuserLEcritureQuandLeSiteResteVerrouilleAuDelaDeLAttente() throws Exception {
        // Arrange
        LocataireId locataire = InventaireFabrique.locataire();
        SiteId site = InventaireFabrique.site();
        SerialisationInventaireAdaptateur serialisation = serialisationAttendant(Duration.ofMillis(50));
        detenteur = verrouiller(locataire, site);

        // Act & Assert
        assertThatThrownBy(() -> serialisation.sousVerrou(locataire, site, () -> "écrit")).isInstanceOf(InventaireOccupe.class);
    }

    @Test
    void doitPropagerUnRefusDeLaBaseAutreQuUneAttenteDepassee() {
        // Arrange
        SerialisationInventaireAdaptateur serialisation = serialisationRefusantLeVerrou(new SQLException("connexion perdue", "08006"));

        // Act & Assert
        assertThatThrownBy(() -> serialisation.sousVerrou(InventaireFabrique.locataire(), InventaireFabrique.site(), () -> "écrit"))
                .isInstanceOf(DataAccessException.class).hasRootCauseMessage("connexion perdue");
    }

    @Test
    void doitPropagerUnRefusSansCauseSql() {
        // Arrange
        SerialisationInventaireAdaptateur serialisation = serialisationRefusantLeVerrou(
                new SQLException("refus", "55P03", new IllegalStateException("pilote interrompu")));

        // Act & Assert
        assertThatThrownBy(() -> serialisation.sousVerrou(InventaireFabrique.locataire(), InventaireFabrique.site(), () -> "écrit"))
                .isInstanceOf(DataAccessException.class).hasRootCauseMessage("pilote interrompu");
    }

    @Test
    void doitEcrireSousVerrouQuandLeSiteEstLibre() {
        // Arrange
        SerialisationInventaireAdaptateur serialisation = serialisationAttendant(Duration.ofMillis(50));

        // Act
        String resultat = serialisation.sousVerrou(InventaireFabrique.locataire(), InventaireFabrique.site(), () -> "écrit");

        // Assert
        assertThat(resultat).isEqualTo("écrit");
    }
    @Test
    void doitExigerUneAttenteDAuMoinsUneMilliseconde() {
        // Arrange
        TransactionTemplate transaction = new TransactionTemplate(transactions);

        // Act & Assert
        assertThatThrownBy(() -> new SerialisationInventaireAdaptateur(transaction, verrous, portee, Duration.ZERO))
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

        // Assert
        assertThat(lus).singleElement().satisfies(stock -> {
            assertThat(stock.denreeId()).isEqualTo(farine.valeur());
            assertThat(stock.quantite()).isEqualByComparingTo("12.5");
        });
    }

    @Test
    void doitNeRienPublierSansDenreeDemandee() {
        // Act
        List<StockTheoriqueVue> aucun = stocks.stocks(InventaireFabrique.locataire(), InventaireFabrique.site().valeur().toString(), Set.of());

        // Assert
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

    @AfterEach
    void libererLeVerrou() throws SQLException {
        if (detenteur != null) {
            detenteur.rollback();
            detenteur.close();
        }
    }

    private SerialisationInventaireAdaptateur serialisationAttendant(Duration attente) {
        return new SerialisationInventaireAdaptateur(new TransactionTemplate(transactions), verrous, portee, attente);
    }

    /** Sérialisation dont la requête du verrou échoue avec {@code refus} ; les autres requêtes vont à la base. */
    private SerialisationInventaireAdaptateur serialisationRefusantLeVerrou(SQLException refus) {
        DataSource defaillante = (DataSource) Proxy.newProxyInstance(DataSource.class.getClassLoader(), new Class<?>[] {DataSource.class},
                (mandataire, methode, arguments) -> switch (methode.getName()) {
                    // Identité propre : sans elle, Spring prendrait la connexion de la transaction liée à la vraie source.
                    case "equals" -> mandataire == arguments[0];
                    case "hashCode" -> System.identityHashCode(mandataire);
                    case "getConnection" -> connexionRefusantLeVerrou((Connection) methode.invoke(source, arguments), refus);
                    default -> methode.invoke(source, arguments);
                });
        return new SerialisationInventaireAdaptateur(new TransactionTemplate(transactions),
                new VerrouTransactionnelPostgresqlAdaptateur(JdbcClient.create(defaillante)), portee, Duration.ofMillis(50));
    }

    private static Connection connexionRefusantLeVerrou(Connection connexion, SQLException refus) {
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(), new Class<?>[] {Connection.class},
                (mandataire, methode, arguments) -> estRequeteDuVerrou(methode.getName(), arguments)
                        ? lever(refus) : invoquer(methode, connexion, arguments));
    }

    private static boolean estRequeteDuVerrou(String methode, Object[] arguments) {
        return methode.startsWith("prepare") && String.valueOf(arguments[0]).contains("pg_advisory_xact_lock");
    }

    private static Object invoquer(Method methode, Connection connexion, Object[] arguments) throws Throwable {
        try {
            return methode.invoke(connexion, arguments);
        } catch (InvocationTargetException echec) {
            throw echec.getCause();
        }
    }

    private static Object lever(SQLException refus) throws SQLException {
        throw refus;
    }

    /** Tient le verrou consultatif du site dans une transaction ouverte, libérée après l'essai. */
    private Connection verrouiller(LocataireId locataire, SiteId site) throws SQLException {
        Connection connexion = source.getConnection();
        connexion.setAutoCommit(false);
        try (PreparedStatement verrou = connexion.prepareStatement("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))")) {
            verrou.setString(1, "inventaire:" + locataire.valeur() + ":" + site.valeur());
            verrou.execute();
        }
        return connexion;
    }

    private UUID priseTermineeAvecUneLigne() {
        UUID locataire = UUID.randomUUID();
        UUID prise = UUID.randomUUID();
        proprietaire().sql("INSERT INTO inventaire.prise (locataire_id, id, site_id, periodicite_id, etat, commencee_par, commencee_le, "
                + "terminee_le) VALUES (:t, :p, :t, :t, 'TERMINEE', 'essai', now(), now())").param("t", locataire).param("p", prise).update();
        proprietaire().sql("INSERT INTO inventaire.ligne_comptage (locataire_id, prise_id, denree_id) VALUES (:t, :p, :t)")
                .param("t", locataire).param("p", prise).update();
        return prise;
    }

    /** La destruction d'un tenant passe en portée plateforme, seule à pouvoir supprimer une prise terminée. */
    private static List<Integer> detruireEnPorteePlateforme(UUID prise) throws SQLException {
        try (Connection plateforme = DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
             Statement destruction = plateforme.createStatement()) {
            destruction.execute("SELECT set_config('app.portee', 'plateforme', false)");
            return List.of(destruction.executeUpdate("DELETE FROM inventaire.ligne_comptage WHERE prise_id = '" + prise + "'"),
                    destruction.executeUpdate("DELETE FROM inventaire.prise WHERE id = '" + prise + "'"));
        }
    }
}
