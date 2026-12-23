package ca.vinaitsolution.vinafoodservice.commun.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;

/**
 * Part du budget de la personne de la requête en cours (ADR 0195), résolue côté serveur à partir des données du tenant, jamais d'un
 * paramètre du client. Aucune implémentation par défaut (refus par défaut, ADR 0101) : chaque implémentation dit elle-même la part,
 * et rend {@link PartBudget.Aucune} faute de permissions résolues.
 */
public interface PartBudgetUtilisateur {

    PartBudget partBudget();
}
