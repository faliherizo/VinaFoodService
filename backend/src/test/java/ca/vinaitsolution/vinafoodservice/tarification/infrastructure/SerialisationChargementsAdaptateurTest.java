package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.ChargementEnCours;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.Occupation;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.SerialisationChargementsContrat;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur.SerialisationChargementsAdaptateur;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Verrou consultatif de transaction contre PostgreSQL (VF-03c) : contrat du port, puis ce que seule la base garantit — les
 * écritures du premier chargement sont visibles du second (READ COMMITTED), celles d'un traitement en échec sont annulées, le
 * délai d'attente ne reste pas appliqué au reste de la transaction, et une autre panne SQL n'est pas prise pour un chargement en
 * cours.
 */
class SerialisationChargementsAdaptateurTest extends IntegrationPostgres implements SerialisationChargementsContrat {

    private static final String ATTENTE_DU_VERROU = """
            SELECT pid FROM pg_stat_activity
            WHERE wait_event_type = 'Lock' AND wait_event = 'advisory' AND query LIKE '%pg_advisory_xact_lock%'""";

    @Autowired
    private PlatformTransactionManager transactions;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private VerrouTransactionnel verrous;

    @Autowired
    private PorteeLocataire portee;

    @Autowired
    private ParametresTarificationRepository parametres;

    @Override
    public SerialisationChargements serialisation(Duration attente) {
        TransactionTemplate transaction = new TransactionTemplate(transactions);
        transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
        return new SerialisationChargementsAdaptateur(transaction, verrous, portee, attente);
    }

    @Override
    public LocataireId locataire() {
        return TarificationFabrique.locataire();
    }

    @Test
    void doitMontrerAuSecondChargementLesEcrituresDuPremier() throws Exception {
        // Arrange
        SerialisationChargements verrou = serialisation(Duration.ofSeconds(DELAI_SECONDES));
        LocataireId locataire = locataire();
        FournisseurId fournisseur = new FournisseurId(UUID.randomUUID());
        Occupation premier = Occupation.prendre(verrou, locataire, fournisseur,
                () -> parametres.enregistrer(TarificationFabrique.parametres(locataire, 40), VersionAgregat.INITIALE));
        CompletableFuture<Optional<ParametresTarification>> second = premier.lancer(
                () -> verrou.sousVerrou(locataire, fournisseur, () -> parametres.charger(locataire)));

        // Act
        boolean premierTermine = premier.terminer();

        // Assert
        assertThat(premierTermine).isTrue();
        assertThat(second.get(DELAI_SECONDES, TimeUnit.SECONDS)).get().extracting(p -> p.seuil().pourcentage()).isEqualTo(40);
    }

    @Test
    void doitAnnulerLesEcrituresDUnTraitementEnEchec() {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);
        LocataireId locataire = locataire();
        catchThrowable(() -> verrou.sousVerrou(locataire, new FournisseurId(UUID.randomUUID()), () -> {
            parametres.enregistrer(TarificationFabrique.parametres(locataire, 40), VersionAgregat.INITIALE);
            throw new IllegalStateException("contrôle interrompu");
        }));

        // Act
        Optional<ParametresTarification> relus = parametres.charger(locataire);

        // Assert
        assertThat(relus).isEmpty();
    }

    @Test
    void doitRetablirLeDelaiDAttenteApresLaPriseDuVerrou() {
        // Arrange
        SerialisationChargements verrou = serialisation(COURTE);

        // Act
        String delai = verrou.sousVerrou(locataire(), new FournisseurId(UUID.randomUUID()),
                () -> jdbc.sql("SELECT current_setting('lock_timeout')").query(String.class).single());

        // Assert
        assertThat(delai).isEqualTo("0");
    }

    @Test
    void doitPropagerUneAutrePanneSqlSansLaPrendrePourUnChargementEnCours() throws Exception {
        // Arrange
        SerialisationChargements verrou = serialisation(Duration.ofSeconds(DELAI_SECONDES));
        LocataireId locataire = locataire();
        FournisseurId fournisseur = new FournisseurId(UUID.randomUUID());
        Occupation premier = Occupation.prendre(verrou, locataire, fournisseur);
        CompletableFuture<Boolean> second = premier.lancer(() -> verrou.sousVerrou(locataire, fournisseur, () -> true));
        int enAttente = processusEnAttenteDuVerrou();

        // Act
        proprietaire().sql("SELECT pg_cancel_backend(:pid)").param("pid", enAttente).query(Boolean.class).single();

        // Assert
        Throwable leve = catchThrowable(() -> second.get(DELAI_SECONDES, TimeUnit.SECONDS));
        assertThat(leve.getCause()).isInstanceOf(DataAccessException.class).isNotInstanceOf(ChargementEnCours.class);
        assertThat(premier.terminer()).isTrue();
    }

    /** Le processus serveur qui attend le verrou consultatif ; au plus {@value #DELAI_SECONDES} s. */
    private static int processusEnAttenteDuVerrou() throws InterruptedException {
        Instant limite = Instant.now().plusSeconds(DELAI_SECONDES);
        Optional<Integer> pid = Optional.empty();
        while (pid.isEmpty() && Instant.now().isBefore(limite)) {
            pid = proprietaire().sql(ATTENTE_DU_VERROU).query(Integer.class).optional();
            Thread.sleep(20);
        }
        return pid.orElseThrow(() -> new IllegalStateException("aucun chargement n'attend le verrou"));
    }
}
