package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Page des commandes envoyées à réceptionner, filtrée par site et fournisseur ; la visibilité de l'utilisateur s'y ajoute. */
public record ListerReceptionsRequete(LocataireId locataire, Optional<SiteId> site, Optional<FournisseurId> fournisseur,
                                      Pagination pagination) {
}
