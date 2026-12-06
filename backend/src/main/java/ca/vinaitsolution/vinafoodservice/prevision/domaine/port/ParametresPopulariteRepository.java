package ca.vinaitsolution.vinafoodservice.prevision.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;

import java.util.Optional;

/** Paramètres de la popularité du tenant, versionnés (ADR 0040). */
public interface ParametresPopulariteRepository {

    Optional<ParametresPopularite> charger(LocataireId locataire);

    /**
     * Écrit les paramètres à la condition que la version enregistrée soit encore {@code versionLue} (absence = version 0).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresPopularite parametres, VersionAgregat versionLue);
}
