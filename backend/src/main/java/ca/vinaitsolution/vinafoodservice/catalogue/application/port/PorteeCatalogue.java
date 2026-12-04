package ca.vinaitsolution.vinafoodservice.catalogue.application.port;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PermissionCatalogue;

/**
 * Portée d'organisation de l'utilisateur de la requête, vue du catalogue (ADR 0101, 0107). Le catalogue appartient au tenant et
 * non à un site : il est ouvert à qui détient la permission sur tout le tenant ou sur au moins un site, et fermé à qui ne la
 * détient sur aucun (utilisateur d'un fournisseur, prestataire sans affectation en cours : échec fermé).
 */
public interface PorteeCatalogue {

    boolean estOuverte(PermissionCatalogue permission);
}
