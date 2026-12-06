package ca.vinaitsolution.vinafoodservice.pilotage.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;

import java.util.Optional;

/** Paramètres des alertes du tenant, versionnés (ADR 0040). */
public interface ParametresAlertesRepository {

    Optional<ParametresAlertes> charger(LocataireId locataire);

    /**
     * Écrit les paramètres à la condition que la version enregistrée soit encore {@code versionLue} (absence = version 0) ; les
     * réglages et les niveaux critiques sont remplacés en entier.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresAlertes parametres, VersionAgregat versionLue);
}
