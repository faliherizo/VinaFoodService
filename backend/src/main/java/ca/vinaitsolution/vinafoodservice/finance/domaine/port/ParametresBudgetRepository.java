package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresBudget;

import java.util.Optional;

/** Seuils d'alerte des budgets du tenant, versionnés (ADR 0040). */
public interface ParametresBudgetRepository {

    Optional<ParametresBudget> charger(LocataireId locataire);

    /**
     * Écrit les seuils à la condition que la version enregistrée soit encore {@code versionLue} (absence = version 0).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(ParametresBudget parametres, VersionAgregat versionLue);
}
