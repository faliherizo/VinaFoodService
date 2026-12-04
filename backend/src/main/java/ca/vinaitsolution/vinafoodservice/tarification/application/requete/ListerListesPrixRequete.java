package ca.vinaitsolution.vinafoodservice.tarification.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;
import java.util.UUID;

/** Listes de prix par page, filtrées par fournisseur et « en quarantaine ». */
public record ListerListesPrixRequete(LocataireId locataire, Optional<UUID> fournisseurId, boolean quarantaine, Pagination pagination) {
}
