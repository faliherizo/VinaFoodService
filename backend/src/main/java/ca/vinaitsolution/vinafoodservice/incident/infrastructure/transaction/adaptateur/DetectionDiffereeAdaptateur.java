package ca.vinaitsolution.vinafoodservice.incident.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.CleVerrou;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DetecterAccesAnormalCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.DetecterAccesAnormalGestionnaire;
import ca.vinaitsolution.vinafoodservice.incident.application.port.DetectionDifferee;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Détection d'accès anormal hors de la requête (ADR 0196) : confiée à un exécuteur à file bornée, elle s'exécute dans sa propre
 * transaction, sous le verrou du sujet pour ce genre d'activité (un seul événement par fenêtre, même entre instances). Ni sa durée ni
 * son issue n'atteignent la requête de connexion ou d'export. Hors requête, un échec ne remonte à personne : il est journalisé (genre,
 * tenant, type d'exception), jamais le sujet. File pleine : un avertissement au premier signal abandonné, puis un résumé (nombre) quand
 * la file reprend ou à l'arrêt. À l'arrêt de l'instance, les signaux encore en file sont abandonnés sans reprise (un seul message, leur
 * nombre) ; leurs entrées restent au journal des accès.
 */
public class DetectionDiffereeAdaptateur implements DetectionDifferee {

    static final String USAGE = "incident.detection";
    private static final Logger JOURNAL = LoggerFactory.getLogger(DetectionDiffereeAdaptateur.class);

    private final ExecutorService executeur;
    private final TransactionTemplate transaction;
    private final VerrouTransactionnel verrou;
    private final DetecterAccesAnormalGestionnaire detection;
    private final AtomicLong abandonnes = new AtomicLong();

    public DetectionDiffereeAdaptateur(ExecutorService executeur, PlatformTransactionManager transactions, VerrouTransactionnel verrou,
                                       DetecterAccesAnormalGestionnaire detection) {
        this.executeur = executeur;
        this.transaction = new TransactionTemplate(transactions);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.verrou = verrou;
        this.detection = detection;
    }

    /** Confie la détection à l'exécuteur ; file pleine, le signal est abandonné et compté. */
    @Override
    public void confier(DetecterAccesAnormalCommande commande) {
        try {
            executeur.execute(() -> detecter(commande));
        } catch (RejectedExecutionException saturee) {
            if (abandonnes.getAndIncrement() == 0) {
                JOURNAL.warn("File de détection d'accès anormal pleine : signaux abandonnés jusqu'au prochain résumé (premier : genre {} "
                        + "du tenant {})", commande.genre(), commande.locataire().valeur());
            }
            return;
        }
        resumerLesAbandons("File de détection d'accès anormal disponible de nouveau");
    }

    /** Arrêt avec le contexte : la détection en cours est interrompue, les signaux en file abandonnés, un seul message. */
    public void arreter() {
        int enFile = executeur.shutdownNow().size();
        if (enFile > 0) {
            JOURNAL.warn("Arrêt de la détection d'accès anormal : {} signaux en file abandonnés, sans reprise", enFile);
        }
        resumerLesAbandons("Arrêt de la détection d'accès anormal");
    }

    private void resumerLesAbandons(String contexte) {
        long nombre = abandonnes.getAndSet(0);
        if (nombre > 0) {
            JOURNAL.warn("{} : {} signaux abandonnés pendant la saturation de la file", contexte, nombre);
        }
    }

    /** Détection dans sa propre transaction, sous le verrou (tenant, genre, sujet) ; un échec est journalisé, sans le sujet. */
    void detecter(DetecterAccesAnormalCommande commande) {
        try {
            transaction.executeWithoutResult(etat -> {
                verrou.prendre(cle(commande));
                detection.traiter(commande);
            });
        } catch (RuntimeException echec) {
            JOURNAL.warn("Détection d'accès anormal en échec : genre {} du tenant {} ({})", commande.genre(), commande.locataire().valeur(),
                    echec.getClass().getSimpleName());
        }
    }

    static CleVerrou cle(DetecterAccesAnormalCommande commande) {
        return new CleVerrou(CleVerrou.duTenant(USAGE, commande.locataire()).valeur() + ":" + commande.genre() + ":" + commande.sujet());
    }
}
