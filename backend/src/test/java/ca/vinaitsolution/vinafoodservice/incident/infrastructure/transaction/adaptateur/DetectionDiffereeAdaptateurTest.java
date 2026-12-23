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
import ca.vinaitsolution.vinafoodservice.incident.doublure.ParametresDetectionMemoire;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.PlatformTransactionManager;

import java.sql.Timestamp;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Détection hors requête sur PostgreSQL réel (ADR 0196) : sous le verrou (tenant, genre, sujet), des détections simultanées du même
 * sujet n'ouvrent qu'un événement ; file pleine, arrêt ou détection en échec, rien ne remonte et le journal ne nomme jamais le sujet.
 */
@ExtendWith(OutputCaptureExtension.class)
class DetectionDiffereeAdaptateurTest extends IntegrationPostgres {

    private static final String SUJET = "sujet-confidentiel-76";
    private static final String AUTRE_SUJET = "autre-sujet-confidentiel-76";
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

    /** Exécuteur synchrone : exécute sur place, ou refuse tant qu'il est saturé ; à l'arrêt, remet les signaux laissés en file. */
    private static final class ExecuteurDeTest extends AbstractExecutorService {

        private final List<Runnable> enFile = new ArrayList<>();
        private boolean sature;
        private boolean arrete;

        @Override
        public void execute(Runnable tache) {
            if (sature) {
                throw new RejectedExecutionException("file pleine");
            }
            tache.run();
        }

        @Override
        public List<Runnable> shutdownNow() {
            arrete = true;
            return List.copyOf(enFile);
        }

        @Override
        public void shutdown() {
            arrete = true;
        }

        @Override
        public boolean isShutdown() {
            return arrete;
        }

        @Override
        public boolean isTerminated() {
            return arrete;
        }

        @Override
        public boolean awaitTermination(long delai, TimeUnit unite) {
            return arrete;
        }
    }

    private DetecterAccesAnormalCommande commande(String sujet) {
        return new DetecterAccesAnormalCommande(locataire, sujet, ActiviteAccesConsignee.Genre.ECHEC_AUTHENTIFICATION);
    }

    private DetectionDiffereeAdaptateur adaptateur(ExecutorService executeur) {
        return new DetectionDiffereeAdaptateur(executeur, transactions, verrou, detection);
    }

    /** Règle d'un échec par quart d'heure, et trois refus de chaque sujet au journal des accès. */
    private void troisRefusAuDelaDuSeuil(String... sujets) {
        RegleDetection unEchec = new RegleDetection(1, Duration.ofMinutes(15));
        ParametresDetection regles = ParametresDetection.parDefaut(locataire, new ParametresDetection.Reglages(unEchec, unEchec));
        regles.remplacer(regles.reglages(), new Modification(VersionAgregat.INITIALE, new Acteur("rssi"), horloge.maintenant()));
        parametres.enregistrer(regles, VersionAgregat.INITIALE);
        List.of(sujets).forEach(sujet -> IntStream.range(0, 3).forEach(rang -> proprietaire().sql("INSERT INTO identite.journal_acces "
                        + "(locataire_id, id, horodatage, nature, sujet) VALUES (:t, :id, :h, 'CONNEXION_REFUSEE', :s)")
                .param("t", locataire.valeur()).param("id", UUID.randomUUID())
                .param("h", Timestamp.from(horloge.maintenant().minusSeconds(rang))).param("s", sujet).update()));
    }

    /** Lance les détections des sujets donnés, chacune sur son fil, libérées ensemble, et attend qu'elles finissent. */
    private void detecterSimultanement(DetectionDiffereeAdaptateur adaptateur, List<String> sujets) throws Exception {
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService executeur = Executors.newFixedThreadPool(sujets.size());
        try {
            List<Future<Object>> taches = sujets.stream().map(sujet -> executeur.submit(() -> {
                depart.await();
                adaptateur.detecter(commande(sujet));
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

    private static int occurrences(String texte, String motif) {
        return texte.split(Pattern.quote(motif), -1).length - 1;
    }

    @Test
    void doitNOuvrirQuUnEvenementQuandDesDetectionsDuMemeSujetSontSimultanees() throws Exception {
        // Arrange
        troisRefusAuDelaDuSeuil(SUJET);

        // Act
        detecterSimultanement(adaptateur(new ExecuteurDeTest()), List.of(SUJET, SUJET, SUJET, SUJET, SUJET, SUJET, SUJET, SUJET));

        // Assert
        assertThat(evenementsOuverts()).isOne();
    }

    /** Contrôle négatif : le même essai sur deux sujets distincts ouvre deux événements ; le compte n'est pas plafonné à un. */
    @Test
    void doitOuvrirUnEvenementParSujetQuandLesDetectionsSimultaneesVisentDeuxSujets() throws Exception {
        // Arrange
        troisRefusAuDelaDuSeuil(SUJET, AUTRE_SUJET);

        // Act
        detecterSimultanement(adaptateur(new ExecuteurDeTest()), List.of(SUJET, AUTRE_SUJET, SUJET, AUTRE_SUJET, SUJET, AUTRE_SUJET));

        // Assert
        assertThat(evenementsOuverts()).isEqualTo(2);
    }

    @Test
    void doitConfierLaDetectionALExecuteur() {
        // Arrange
        troisRefusAuDelaDuSeuil(SUJET);
        DetectionDiffereeAdaptateur adaptateur = adaptateur(new ExecuteurDeTest());

        // Act
        adaptateur.confier(commande(SUJET));

        // Assert
        assertThat(evenementsOuverts()).isOne();
    }

    @Test
    void doitAbandonnerSansErreurEtNAvertirQuUneFoisQuandLaFileEstPleine(CapturedOutput sortie) {
        // Arrange
        ExecuteurDeTest executeur = new ExecuteurDeTest();
        executeur.sature = true;
        DetectionDiffereeAdaptateur adaptateur = adaptateur(executeur);
        adaptateur.confier(commande(SUJET));

        // Act
        Throwable echec = catchThrowable(() -> adaptateur.confier(commande(SUJET)));

        // Assert
        assertThat(echec).isNull();
        assertThat(occurrences(sortie.getOut(), "pleine : signaux abandonnés jusqu'au prochain résumé (premier : genre ECHEC_AUTHENTIFICATION "
                + "du tenant " + locataire.valeur() + ")")).isOne();
        assertThat(sortie.getOut()).doesNotContain(SUJET);
    }

    @Test
    void doitResumerLesSignauxAbandonnesQuandLaFileReprend(CapturedOutput sortie) {
        // Arrange
        ExecuteurDeTest executeur = new ExecuteurDeTest();
        executeur.sature = true;
        DetectionDiffereeAdaptateur adaptateur = adaptateur(executeur);
        adaptateur.confier(commande(SUJET));
        adaptateur.confier(commande(SUJET));
        executeur.sature = false;

        // Act
        adaptateur.confier(commande(SUJET));

        // Assert
        assertThat(sortie.getOut()).contains("disponible de nouveau : 2 signaux abandonnés pendant la saturation de la file")
                .doesNotContain(SUJET);
    }

    @Test
    void doitAbandonnerALArretLesSignauxEnFileEnUnSeulMessage(CapturedOutput sortie) {
        // Arrange
        ExecuteurDeTest executeur = new ExecuteurDeTest();
        executeur.enFile.addAll(List.of(() -> { }, () -> { }, () -> { }));
        executeur.sature = true;
        DetectionDiffereeAdaptateur adaptateur = adaptateur(executeur);
        adaptateur.confier(commande(SUJET));

        // Act
        adaptateur.arreter();

        // Assert
        assertThat(executeur.isShutdown()).isTrue();
        assertThat(sortie.getOut()).contains("Arrêt de la détection d'accès anormal : 3 signaux en file abandonnés, sans reprise")
                .contains("Arrêt de la détection d'accès anormal : 1 signaux abandonnés pendant la saturation de la file")
                .doesNotContain(SUJET);
    }

    @Test
    void doitSArreterSansAvertissementQuandRienNAttend(CapturedOutput sortie) {
        // Arrange
        ExecuteurDeTest executeur = new ExecuteurDeTest();
        DetectionDiffereeAdaptateur adaptateur = adaptateur(executeur);

        // Act
        adaptateur.arreter();

        // Assert
        assertThat(executeur.isShutdown()).isTrue();
        assertThat(sortie.getOut()).doesNotContain("Arrêt de la détection d'accès anormal");
    }

    @Test
    void doitJournaliserUneDetectionEnEchecSansNommerLeSujet(CapturedOutput sortie) {
        // Arrange
        DetecterAccesAnormalGestionnaire defaillante = new DetecterAccesAnormalGestionnaire(new DetecterAccesAnormalGestionnaire.Registres(
                new EvenementSecuriteMemoire(), new ParametresDetectionMemoire()), (tenant, sujet, genre, depuis) -> {
                    throw new IllegalStateException(sujet);
                }, new DetecterAccesAnormalGestionnaire.Services(IncidentFabrique.horloge(), UUID::randomUUID, evenement -> { },
                new ParametresDetection.Reglages(new RegleDetection(1, Duration.ofMinutes(15)), new RegleDetection(1, Duration.ofMinutes(15)))));
        DetectionDiffereeAdaptateur adaptateur = new DetectionDiffereeAdaptateur(new ExecuteurDeTest(), transactions, verrou, defaillante);

        // Act
        Throwable echec = catchThrowable(() -> adaptateur.detecter(commande(SUJET)));

        // Assert
        assertThat(echec).isNull();
        assertThat(sortie.getOut()).contains("en échec : genre ECHEC_AUTHENTIFICATION du tenant " + locataire.valeur()
                + " (IllegalStateException)").doesNotContain(SUJET);
    }
}
