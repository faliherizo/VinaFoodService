package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.entite.ParametresSynchronisation;

import java.util.Optional;

/** Paramètres de la synchronisation du tenant, versionnés (ADR 0040). */
public interface ParametresSynchronisationRepository {

    Optional<ParametresSynchronisation> charger(LocataireId locataire);

    /**
     * Écrit les paramètres à la condition que la version enregistrée soit encore {@code versionLue} (absence = version 0).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresSynchronisation parametres, VersionAgregat versionLue);
}
