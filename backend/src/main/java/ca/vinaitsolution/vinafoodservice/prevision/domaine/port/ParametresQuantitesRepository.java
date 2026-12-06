package ca.vinaitsolution.vinafoodservice.prevision.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;

import java.util.Optional;

/** Paramètres des quantités recommandées du tenant, versionnés (ADR 0040). */
public interface ParametresQuantitesRepository {

    Optional<ParametresQuantites> charger(LocataireId locataire);

    /**
     * Écrit les paramètres à la condition que la version enregistrée soit encore {@code versionLue} (absence = version 0).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresQuantites parametres, VersionAgregat versionLue);
}
