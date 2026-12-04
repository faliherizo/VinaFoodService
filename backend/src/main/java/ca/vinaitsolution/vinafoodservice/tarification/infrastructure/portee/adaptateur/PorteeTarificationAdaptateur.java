package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.portee.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import org.springframework.stereotype.Component;

/**
 * Portée de la tarification lue dans les permissions effectives de la requête (ADR 0101, 0107) : ouverte seulement à une permission
 * valant pour tout le tenant. Une permission restreinte à des sites — chef de site, prestataire, fournisseur — la ferme, en échec
 * fermé, tant que la portée par organisation n'est pas publiée par le module identite (VF-03, décision en attente).
 */
@Component
public class PorteeTarificationAdaptateur implements PorteeTarification {

    private final PorteeUtilisateur portee;

    public PorteeTarificationAdaptateur(PorteeUtilisateur portee) {
        this.portee = portee;
    }

    @Override
    public boolean estOuverte(PermissionTarification permission) {
        return portee.installationsAutorisees(permission.code()).isEmpty();
    }
}
