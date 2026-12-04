package ca.vinaitsolution.vinafoodservice.recette.infrastructure.portee.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.recette.application.port.PorteeRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;
import org.springframework.stereotype.Component;

/**
 * Portée du bottin lue dans les permissions effectives de la requête (ADR 0107) : tout le tenant, ou au moins un site ;
 * l'approbation, qui active une version pour tous les sites, exige tout le tenant.
 */
@Component
public class PorteeRecetteAdaptateur implements PorteeRecette {

    private final PorteeUtilisateur portee;

    public PorteeRecetteAdaptateur(PorteeUtilisateur portee) {
        this.portee = portee;
    }

    @Override
    public boolean estOuverte(PermissionRecette permission) {
        return portee.installationsAutorisees(permission.code())
                .map(sites -> permission != PermissionRecette.APPROUVER && !sites.isEmpty()).orElse(true);
    }
}
