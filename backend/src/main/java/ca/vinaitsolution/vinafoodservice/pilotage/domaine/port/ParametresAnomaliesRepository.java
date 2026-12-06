package ca.vinaitsolution.vinafoodservice.pilotage.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;

import java.util.Optional;

/** Paramètres de la détection d'anomalies du tenant, versionnés (ADR 0040). */
public interface ParametresAnomaliesRepository {

    Optional<ParametresAnomalies> charger(LocataireId locataire);

    /**
     * Écrit les paramètres à la condition que la version enregistrée soit encore {@code versionLue} (absence = version 0) ; les
     * réglages sont remplacés en entier.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresAnomalies parametres, VersionAgregat versionLue);
}
