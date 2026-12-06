package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.critere.CriteresCommandes;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

/** Page de commandes selon les filtres saisis ; la visibilité de l'utilisateur s'y ajoute. */
public record ListerCommandesRequete(LocataireId locataire, CriteresCommandes.Filtres filtres, Pagination pagination) {
}
