package ca.vinaitsolution.vinafoodservice.incident.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.CleVerrou;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.VerrouTransactionnel;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DetecterAccesAnormalCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire.DetecterAccesAnormalGestionnaire;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

/**
 * Détection d'accès anormal hors de la requête (ADR 0196) : confiée à un exécuteur à file bornée, elle s'exécute dans sa propre
 * transaction, sous le verrou du sujet pour ce genre d'activité (un seul événement par fenêtre, même entre instances). Ni sa durée ni
 * son issue n'atteignent la requête de connexion ou d'export. Hors requête, un échec ne remonte à personne : il est journalisé (genre,
 * tenant, type d'exception), jamais le sujet.
 */
public class DetectionDiffereeAdaptateur {

    static final String USAGE = "incident.detection";
    private static final Logger JOURNAL = LoggerFactory.getLogger(DetectionDiffereeAdaptateur.class);

    private final Executor executeur;
    private final TransactionTemplate transaction;
    private final VerrouTransactionnel verrou;
    private final DetecterAccesAnormalGestionnaire detection;

    public DetectionDiffereeAdaptateur(Executor executeur, PlatformTransactionManager transactions, VerrouTransactionnel verrou,
                                       DetecterAccesAnormalGestionnaire detection) {
        this.executeur = executeur;
        this.transaction = new TransactionTemplate(transactions);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.verrou = verrou;
        this.detection = detection;
    }

    /** Confie la détection à l'exécuteur ; file pleine, le signal est abandonné et journalisé (l'entrée reste au journal des accès). */
    public void confier(DetecterAccesAnormalCommande commande) {
        try {
            executeur.execute(() -> detecter(commande));
        } catch (RejectedExecutionException saturee) {
            JOURNAL.warn("Détection d'accès anormal abandonnée, file pleine : genre {} du tenant {}", commande.genre(),
                    commande.locataire().valeur());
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
