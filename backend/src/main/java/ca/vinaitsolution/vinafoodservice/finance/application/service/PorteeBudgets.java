package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetHorsPortee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Portée des budgets lue dans les permissions effectives de la requête (ADR 0101) : tout le tenant (vide), ou les sites où la permission
 * vaut — ceux que dessert le prestataire de la personne. Une permission qui ne vaut nulle part est refusée (échec fermé).
 */
public record PorteeBudgets(PorteeUtilisateur portee) {

    /**
     * @return vide pour tout le tenant, sinon les sites autorisés (au moins un)
     * @throws BudgetHorsPortee si la permission ne vaut ni sur le tenant ni sur un site
     */
    public Optional<Set<SiteId>> sites(PermissionBudget permission) {
        Optional<Set<UUID>> installations = portee.installationsAutorisees(permission.code());
        if (installations.filter(Set::isEmpty).isPresent()) {
            throw new BudgetHorsPortee();
        }
        return installations.map(ids -> ids.stream().map(SiteId::new).collect(Collectors.toUnmodifiableSet()));
    }

    /** La permission vaut-elle sur ce site ? */
    public boolean couvre(PermissionBudget permission, SiteId site) {
        return portee.installationsAutorisees(permission.code()).map(ids -> ids.contains(site.valeur())).orElse(true);
    }
}
