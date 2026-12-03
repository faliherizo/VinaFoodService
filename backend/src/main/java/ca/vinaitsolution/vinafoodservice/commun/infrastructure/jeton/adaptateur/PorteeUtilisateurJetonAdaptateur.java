package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Portée lue dans les permissions résolues pour la requête en cours ; sans elles, aucune installation (échec fermé). */
@Component
public class PorteeUtilisateurJetonAdaptateur implements PorteeUtilisateur {

    @Override
    public Optional<Set<UUID>> installationsAutorisees(String permission) {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (authentification == null || !(authentification.getDetails() instanceof PermissionsEffectivesVue effectives)) {
            return Optional.of(Set.of());
        }
        return effectives.installationsAutorisees(permission);
    }
}
