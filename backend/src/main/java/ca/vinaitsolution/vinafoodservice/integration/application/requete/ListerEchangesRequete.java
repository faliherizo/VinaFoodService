package ca.vinaitsolution.vinafoodservice.integration.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

import java.util.Optional;

/** Journal des échanges, d'un fournisseur ou de tous. */
public record ListerEchangesRequete(LocataireId locataire, Optional<FournisseurId> fournisseur, Pagination pagination) {
}
