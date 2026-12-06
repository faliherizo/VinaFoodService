package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.transaction.adaptateur;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Transaction Spring en lecture seule d'une lecture composée (VF-34b, ADR 0163) : propagation REQUIRED, si bien que chaque port publié
 * annoté {@code @Transactional} s'y joint au lieu d'ouvrir la sienne (un BEGIN, un COMMIT, une connexion). Le contexte du tenant
 * ({@code set_config(..., true)}) posé par chaque port reste local à cette transaction et vaut le même tenant ; la RLS s'applique à
 * chaque requête comme avant.
 *
 * <p>La transaction est toujours annulée à la fin : elle n'a rien écrit, et l'annulation demandée par l'appelant évite qu'un port en
 * échec — qui marque la transaction partagée « à annuler » — ne fasse échouer toute la lecture au moment de la validation. Une source
 * en échec reste ainsi annoncée indisponible sans éteindre les autres (ADR 0149, 0155).
 */
@Component
public class LectureUniquePilotageAdaptateur implements LectureUniquePilotage {

    private final TransactionTemplate transaction;

    public LectureUniquePilotageAdaptateur(PlatformTransactionManager gestionnaire) {
        this.transaction = new TransactionTemplate(gestionnaire);
        this.transaction.setReadOnly(true);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.transaction.setName("pilotage.lecture-composee");
    }

    @Override
    public <T> T lire(Supplier<T> lecture) {
        return transaction.execute(statut -> {
            statut.setRollbackOnly();
            return lecture.get();
        });
    }
}
