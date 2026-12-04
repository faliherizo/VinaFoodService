package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.portee.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.PorteeCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PermissionCatalogue;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import org.springframework.stereotype.Component;

/**
 * Portée du catalogue lue dans les permissions effectives de la requête (ADR 0107) : tout le tenant, ou au moins un site ; une
 * permission restreinte à aucun site ferme le catalogue.
 */
@Component
public class PorteeCatalogueAdaptateur implements PorteeCatalogue {

    private final PorteeUtilisateur portee;

    public PorteeCatalogueAdaptateur(PorteeUtilisateur portee) {
        this.portee = portee;
    }

    @Override
    public boolean estOuverte(PermissionCatalogue permission) {
        return portee.installationsAutorisees(permission.code()).map(sites -> !sites.isEmpty()).orElse(true);
    }
}
