package ca.vinaitsolution.vinafoodservice.commun.application.port;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Portée de l'utilisateur de la requête en cours (MT-07) : les installations où une permission vaut. Vide = tout le tenant.
 */
public interface PorteeUtilisateur {

    Optional<Set<UUID>> installationsAutorisees(String permission);

    /** La permission vaut-elle pour cette installation (UUID textuel) : tout le tenant, ou parmi celles autorisées ? */
    default boolean autorise(String permission, String installation) {
        return installationsAutorisees(permission)
                .map(installations -> installations.contains(UUID.fromString(installation))).orElse(true);
    }
}
