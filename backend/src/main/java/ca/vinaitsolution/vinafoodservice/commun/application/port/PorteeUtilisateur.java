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

    /**
     * Fournisseur (UUID textuel de l'organisation partenaire) auquel l'utilisateur est rattaché (ADR 0139) ; vide pour le donneur
     * d'ordre, un prestataire, ou faute de permissions résolues (échec fermé).
     */
    /**
     * La permission est-elle détenue, sur quelque portée que ce soit ? Une permission détenue par un utilisateur rattaché à un
     * fournisseur ne vaut sur aucun site (ADR 0107) : seule cette question la distingue d'une permission absente (ADR 0139). Par
     * défaut, détenue si elle vaut sur tout le tenant ou sur au moins un site (échec fermé).
     */
    default boolean detient(String permission) {
        return installationsAutorisees(permission).map(installations -> !installations.isEmpty()).orElse(true);
    }

    default Optional<String> fournisseurRattache() {
        return Optional.empty();
    }
}
