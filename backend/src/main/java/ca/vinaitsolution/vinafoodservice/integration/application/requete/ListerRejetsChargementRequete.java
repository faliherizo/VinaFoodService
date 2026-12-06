package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChargementComptableId;

/** Lignes mises en quarantaine par un chargement comptable (VF-27). */
public record ListerRejetsChargementRequete(LocataireId locataire, ChargementComptableId chargement, Pagination pagination) {
}
