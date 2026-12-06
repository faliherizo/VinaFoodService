package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;

import java.util.Optional;

/** Budgets du tenant : révisions en ajout seul, approbation et version sur la version lue (ADR 0040, 0159). */
public interface BudgetRepository {

    /**
     * Ajoute un budget et sa première révision.
     *
     * @throws ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetDejaSaisi si le site a déjà un budget pour l'exercice
     */
    void ajouter(Budget budget);

    Optional<Budget> charger(LocataireId locataire, BudgetId budget);

    /**
     * Ajoute les révisions nouvelles, consigne l'approbation de la révision courante et la version, à la condition que la version
     * enregistrée soit encore {@code versionLue}.
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente sinon, en nommant l'auteur
     */
    void enregistrer(Budget budget, VersionAgregat versionLue);
}
