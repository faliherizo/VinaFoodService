package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.BudgetSitePilotageVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Consommation au jour des budgets approuvés des sites (VF-41, EF-51 → EF-47), lue en une fois pour tous les sites examinés
 * (ADR 0163). Un site sans budget approuvé pour l'exercice du jour ne rend rien.
 */
public interface BudgetsPilotage {

    List<BudgetSitePilotageVue> consommations(LocataireId locataire, Set<UUID> sites, LocalDate jour);
}
