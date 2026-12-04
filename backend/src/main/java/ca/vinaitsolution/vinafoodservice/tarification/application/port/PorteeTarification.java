package ca.vinaitsolution.vinafoodservice.tarification.application.port;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;

/**
 * Portée d'organisation de l'utilisateur, vue de la tarification (ADR 0101, 0107). Les prix et contrats appartiennent au donneur
 * d'ordre : ils sont ouverts à qui détient la permission sur tout le tenant, et fermés à qui ne la détient que sur certains sites
 * ou sur aucun (utilisateur d'un fournisseur ou d'un prestataire : échec fermé, jusqu'à ce que sa portée propre soit exposée).
 */
public interface PorteeTarification {

    boolean estOuverte(PermissionTarification permission);

    /** @throws TarificationHorsPortee si la permission ne vaut pas sur tout le tenant */
    default void exiger(PermissionTarification permission) {
        if (!estOuverte(permission)) {
            throw new TarificationHorsPortee();
        }
    }
}
