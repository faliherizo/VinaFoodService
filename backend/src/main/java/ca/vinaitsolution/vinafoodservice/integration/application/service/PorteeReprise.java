package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.RepriseHorsPortee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.Objects;

/**
 * La reprise vaut pour tout le tenant (ADR 0136) : la permission doit y être détenue sans restriction de site. Une permission
 * limitée à des sites (prestataire) ou à aucun (fournisseur) est refusée, échec fermé (ADR 0107).
 */
public record PorteeReprise(PorteeUtilisateur portee) {

    public PorteeReprise {
        Objects.requireNonNull(portee, "portee");
    }

    /** @throws RepriseHorsPortee si la permission ne vaut pas sur tout le tenant */
    public void exigerToutLeTenant(PermissionIntegration permission) {
        if (portee.installationsAutorisees(permission.code()).isPresent()) {
            throw new RepriseHorsPortee();
        }
    }
}
