package ca.vinaitsolution.vinafoodservice.identite.application.port;

import java.util.Set;

/**
 * Permissions que le catalogue marque comme fonctions administratives (ENF-10, ADR 0111) : le tenant peut y exiger le second
 * facteur. Port distinct de {@link PermissionsConnues} : la protection de session n'a besoin que de ce marquage.
 */
public interface PermissionsAdministratives {

    Set<String> administratives();
}
