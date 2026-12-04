package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PermissionRecette;

/**
 * Portée d'organisation de l'utilisateur de la requête, vue du bottin (ADR 0101, 0107). Le bottin appartient au tenant : lire,
 * écrire et proposer sont ouverts sur tout le tenant ou au moins un site ; approuver exige tout le tenant, puisqu'une version
 * active vaut pour tous les sites. Sinon échec fermé.
 */
public interface PorteeRecette {

    boolean estOuverte(PermissionRecette permission);
}
