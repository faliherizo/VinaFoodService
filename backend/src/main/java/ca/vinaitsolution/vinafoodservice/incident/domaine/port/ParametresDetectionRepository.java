package ca.vinaitsolution.vinafoodservice.incident.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;

import java.util.Optional;

/** Règles de détection enregistrées par le tenant, versionnées (ADR 0040) ; absentes, celles de la plateforme s'appliquent. */
public interface ParametresDetectionRepository {

    Optional<ParametresDetection> charger(LocataireId locataire);

    /**
     * Écrit les règles à la condition que la version enregistrée soit encore {@code versionLue} (absence = version 0).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresDetection parametres, VersionAgregat versionLue);
}
