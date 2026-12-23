package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationBudgetPublieeVue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par la finance (VF-41, ADR 0169) : consommation au jour du budget approuvé de chaque site demandé, pour l'exercice du
 * jour, calculée comme l'écran des budgets (EF-51). Un site sans budget approuvé, inconnu ou d'un autre tenant ne rend rien. Une
 * lecture pour tous les sites (ADR 0163), au plus {@value #SITES_MAX} ; la portée est celle de l'appelant, qui ne passe que les
 * sites où la personne lit les budgets, avec sa part (ADR 0195) : le site entier, la seule part de son prestataire (ses budgets
 * approuvés et les écritures que leurs périodes couvrent ; un site où il n'en a aucun ne rend rien), ou aucune, qui ne rend rien.
 */
public interface ConsommationBudgetsPubliee {

    int SITES_MAX = 200;

    /** @throws IllegalArgumentException au-delà de {@value #SITES_MAX} sites */
    List<ConsommationBudgetPublieeVue> consommations(LocataireId locataire, Set<UUID> sites, LocalDate jour, PartBudget part);
}
