package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PartBudgetUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetHorsPortee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Portée des budgets lue dans les permissions effectives de la requête (ADR 0101) : tout le tenant (vide), ou les sites où la permission
 * vaut — ceux que dessert le prestataire de la personne. Une permission qui ne vaut nulle part est refusée (échec fermé). La part
 * (ADR 0195) est positive : le site entier pour le donneur d'ordre, la part de son prestataire, ou aucune — qui ne vaut sur aucun site.
 */
public record PorteeBudgets(PorteeUtilisateur portee, PartBudgetUtilisateur parts) {

    /**
     * @return vide pour tout le tenant, sinon les sites autorisés (au moins un)
     * @throws BudgetHorsPortee si la permission ne vaut ni sur le tenant ni sur un site, ou si la personne n'a aucune part du budget
     */
    public Optional<Set<SiteId>> sites(PermissionBudget permission) {
        Optional<Set<UUID>> installations = portee.installationsAutorisees(permission.code());
        if (part() instanceof PartBudget.Aucune || installations.filter(Set::isEmpty).isPresent()) {
            throw new BudgetHorsPortee();
        }
        return installations.map(ids -> ids.stream().map(SiteId::new).collect(Collectors.toUnmodifiableSet()));
    }

    /** Part du budget de la personne, résolue par le serveur à chaque requête. */
    public PartBudget part() {
        return parts.partBudget();
    }

    /** Le budget de ce prestataire est-il de la part de la personne : tous pour le donneur d'ordre, les siens pour un prestataire ? */
    public boolean voit(UUID prestataireDuBudget) {
        return part().voit(prestataireDuBudget);
    }

    /** La permission vaut-elle sur ce site, pour une personne qui a une part du budget ? */
    public boolean couvre(PermissionBudget permission, SiteId site) {
        return !(part() instanceof PartBudget.Aucune)
                && portee.installationsAutorisees(permission.code()).map(ids -> ids.contains(site.valeur())).orElse(true);
    }
}
