package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PerimetreTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

/**
 * Portée d'organisation de l'utilisateur, vue de la tarification (ADR 0101, 0107, 0139) : le périmètre qu'une permission détenue lui
 * ouvre — tout le tenant, son fournisseur, ou ses sites. Sans aucun des trois, la tarification lui est fermée (échec fermé).
 */
public interface PorteeTarification {

    /** @throws TarificationHorsPortee si la permission ne vaut ni sur le tenant, ni pour un fournisseur rattaché, ni sur un site */
    PerimetreTarification perimetre(PermissionTarification permission);

    /** Écritures de la conseillère : @throws TarificationHorsPortee si la permission ne vaut pas sur tout le tenant */
    default void exiger(PermissionTarification permission) {
        if (!perimetre(permission).estToutLeTenant()) {
            throw new TarificationHorsPortee();
        }
    }
}
