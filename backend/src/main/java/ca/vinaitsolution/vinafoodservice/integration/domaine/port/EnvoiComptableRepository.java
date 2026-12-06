package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiComptable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiComptableId;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Boîte d'envoi comptable (VF-27, ADR 0161) : un envoi par fait et par nature. */
public interface EnvoiComptableRepository {

    /** Programme l'envoi ; faux, sans rien écrire, si ce fait a déjà le sien pour cette nature (idempotence). */
    boolean programmer(EnvoiComptable envoi);

    /** Réserve au plus {@code limite} envois dus, leur prochain essai repoussé de {@code bail} avant tout appel. */
    List<EnvoiComptable> reserver(LocataireId locataire, Instant maintenant, Duration bail, int limite);

    Optional<EnvoiComptable> charger(LocataireId locataire, EnvoiComptableId envoi);

    /** Enregistre le suivi de l'envoi. */
    void enregistrer(EnvoiComptable envoi);
}
