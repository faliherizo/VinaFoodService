package ca.vinaitsolution.vinafoodservice.incident.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.ActiviteAccesConsignee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DetecterAccesAnormalCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.DetecterAccesAnormalGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.ParametresDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;
import ca.vinaitsolution.vinafoodservice.incident.doublure.EvenementSecuriteMemoire;
import ca.vinaitsolution.vinafoodservice.incident.doublure.IncidentFabrique;
import ca.vinaitsolution.vinafoodservice.incident.doublure.SeuilsDetectionMemoire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.PlatformTransactionManager;

import java.sql.Timestamp;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Détection hors requête sur PostgreSQL réel (ADR 0196) : sous le verrou (tenant, genre, sujet), des détections simultanées du même
 * sujet n'ouvrent qu'un événement ; file pleine ou détection en échec, rien ne remonte et le journal ne nomme jamais le sujet.
 */
@ExtendWith(OutputCaptureExtension.class)
class DetectionDiffereeAdaptateurTest extends IntegrationPostgres {

    private static final String SUJET = "sujet-confidentiel-76";
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private PlatformTransactionManager transactions;

    @Autowired
    private VerrouTransactionnel verrou;

    @Autowired
    private DetecterAccesAnormalGestionnaire detection;

    @Autowired
    private ParametresDetectionRepository parametres;

    @Autowired
    private Horloge horloge;

    private DetecterAccesAnormalCommande commande() {
        return new DetecterAccesAnormalCommande(locataire, SUJET, ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION);
    }

    /** Règle d'un échec par quart d'heure, et trois refus du sujet au journal des accès. */
    private void troisRefusAuDelaDuSeuil() {
        RegleDetection unEchec = new RegleDetection(1, Duration.ofMinutes(15));
        ParametresDetection regles = ParametresDetection.parDefaut(locataire, new ParametresDetection.Reglages(unEchec, unEchec));
        regles.remplacer(regles.reglages(), new Modification(VersionAgregat.INITIALE, new Acteur("rssi"), horloge.maintenant()));
        parametres.enregistrer(regles, VersionAgregat.INITIALE);
        IntStream.range(0, 3).forEach(rang -> proprietaire().sql("INSERT INTO identite.journal_acces (locataire_id, id, horodatage, nature, sujet) "
                        + "VALUES (:t, :id, :h, 'CONNEXION_REFUSEE', :s)").param("t", locataire.valeur()).param("id", UUID.randomUUID())
                .param("h", Timestamp.from(horloge.maintenant().minusSeconds(rang))).param("s", SUJET).update());
    }

    /** Lance les détections du même sujet sur autant de fils, libérés ensemble, et attend qu'elles finissent. */
    private void detecterSimultanement(DetectionDiffereeAdaptateur adaptateur, int fils) throws Exception {
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService executeur = Executors.newFixedThreadPool(fils);
        try {
            List<Future<Object>> taches = IntStream.range(0, fils).mapToObj(rang -> executeur.submit(() -> {
                depart.await();
                adaptateur.detecter(commande());
                return (Object) null;
            })).toList();
            depart.countDown();
            for (Future<Object> tache : taches) {
                tache.get();
            }
        } finally {
            executeur.shutdown();
        }
    }

    private long evenementsOuverts() {
        return proprietaire().sql("SELECT count(*) FROM incident.evenement_securite WHERE locataire_id = :t AND clos_le IS NULL")
                .param("t", locataire.valeur()).query(Long.class).single();
    }

    @Test
    void doitNOuvrirQuUnEvenementQuandDesDetectionsDuMemeSujetSontSimultanees() throws Exception {
        // Arrange
        troisRefusAuDelaDuSeuil();
        DetectionDiffereeAdaptateur adaptateur = new DetectionDiffereeAdaptateur(Runnable::run, transactions, verrou, detection);

        // Act
        detecterSimultanement(adaptateur, 8);

        // Assert
        assertThat(evenementsOuverts()).isOne();
    }

    @Test
    void doitConfierLaDetectionALExecuteur() {
        // Arrange
        troisRefusAuDelaDuSeuil();
        DetectionDiffereeAdaptateur adaptateur = new DetectionDiffereeAdaptateur(Runnable::run, transactions, verrou, detection);

        // Act
        adaptateur.confier(commande());

        // Assert
        assertThat(evenementsOuverts()).isOne();
    }

    @Test
    void doitAbandonnerSansErreurUnSignalQuandLaFileEstPleine(CapturedOutput sortie) {
        // Arrange
        DetectionDiffereeAdaptateur adaptateur = new DetectionDiffereeAdaptateur(tache -> {
            throw new RejectedExecutionException("file pleine");
        }, transactions, verrou, detection);

        // Act
        Throwable echec = catchThrowable(() -> adaptateur.confier(commande()));

        // Assert
        assertThat(echec).isNull();
        assertThat(sortie.getOut()).contains("file pleine : genre ECHEC_AUTHENTIFICATION du tenant " + locataire.valeur())
                .doesNotContain(SUJET);
    }

    @Test
    void doitJournaliserUneDetectionEnEchecSansNommerLeSujet(CapturedOutput sortie) {
        // Arrange
        DetecterAccesAnormalGestionnaire defaillante = new DetecterAccesAnormalGestionnaire(new DetecterAccesAnormalGestionnaire.Registres(
                new EvenementSecuriteMemoire(), new SeuilsDetectionMemoire()), (tenant, sujet, genre, depuis) -> {
                    throw new IllegalStateException(sujet);
                }, new DetecterAccesAnormalGestionnaire.Services(IncidentFabrique.horloge(), UUID::randomUUID, evenement -> { },
                new ParametresDetection.Reglages(new RegleDetection(1, Duration.ofMinutes(15)), new RegleDetection(1, Duration.ofMinutes(15)))));
        DetectionDiffereeAdaptateur adaptateur = new DetectionDiffereeAdaptateur(Runnable::run, transactions, verrou, defaillante);

        // Act
        Throwable echec = catchThrowable(() -> adaptateur.detecter(commande()));

        // Assert
        assertThat(echec).isNull();
        assertThat(sortie.getOut()).contains("en échec : genre ECHEC_AUTHENTIFICATION du tenant " + locataire.valeur()
                + " (IllegalStateException)").doesNotContain(SUJET);
    }
}
