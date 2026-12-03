package ca.vinaitsolution.vinafoodservice.retention.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Archive du tenant, éventuellement filtrée par catégorie. */
public record ListerArchivesRequete(LocataireId locataire, Optional<String> categorie, Pagination pagination) {
}
