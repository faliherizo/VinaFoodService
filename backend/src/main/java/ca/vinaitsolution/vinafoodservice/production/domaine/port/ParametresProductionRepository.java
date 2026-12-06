package ca.vinaitsolution.vinafoodservice.production.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;

import java.util.Optional;

/** Paramètres de production du tenant, versionnés (ADR 0040). */
public interface ParametresProductionRepository {

    Optional<ParametresProduction> charger(LocataireId locataire);

    /**
     * Écrit les paramètres à la condition que la version enregistrée soit encore {@code versionLue} (absence = version 0).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresProduction parametres, VersionAgregat versionLue);
}
