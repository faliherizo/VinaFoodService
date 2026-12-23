package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PartBudgetUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Portée et part du budget lues dans les permissions résolues pour la requête en cours ; sans elles, aucune installation et aucune
 * part (échec fermé).
 */
@Component
public class PorteeUtilisateurJetonAdaptateur implements PorteeUtilisateur, PartBudgetUtilisateur {

    @Override
    public Optional<Set<UUID>> installationsAutorisees(String permission) {
        return effectives().map(effectives -> effectives.installationsAutorisees(permission)).orElseGet(() -> Optional.of(Set.of()));
    }

    @Override
    public boolean detient(String permission) {
        return effectives().map(effectives -> effectives.detient(permission)).orElse(false);
    }

    @Override
    public Optional<String> fournisseurRattache() {
        return effectives().flatMap(PermissionsEffectivesVue::fournisseur).map(UUID::toString);
    }

    @Override
    public PartBudget partBudget() {
        return effectives().map(PermissionsEffectivesVue::partBudget).orElseGet(PartBudget.Aucune::new);
    }

    private static Optional<PermissionsEffectivesVue> effectives() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        return authentification != null && authentification.getDetails() instanceof PermissionsEffectivesVue effectives
                ? Optional.of(effectives) : Optional.empty();
    }
}
