package ca.vinaitsolution.vinafoodservice.menu.application.critere;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Filtre de la liste des cycles : les seuls sites à lister, déjà réduits à la portée de l'utilisatrice par l'application (un
 * ensemble vide ne liste rien), ou aucun filtre pour tout le tenant.
 */
public record CriteresCycles(Optional<Set<UUID>> sites) {

    public CriteresCycles {
        sites = sites.map(Set::copyOf);
    }
}
