package ca.vinaitsolution.vinafoodservice.recette.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.ParametresNutrition;

import java.util.Optional;

/** Paramètres de nutrition du tenant, versionnés (ADR 0040) ; vide : jamais enregistrés. */
public interface ParametresNutritionRepository {

    Optional<ParametresNutrition> charger(LocataireId locataire);

    /**
     * Enregistre les paramètres si la version en base (0 s'il n'y en a pas) est encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon
     */
    void enregistrer(ParametresNutrition parametres, VersionAgregat versionLue);
}
