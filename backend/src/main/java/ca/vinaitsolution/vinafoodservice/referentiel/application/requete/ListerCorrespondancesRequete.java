package ca.vinaitsolution.vinafoodservice.referentiel.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId;

import java.time.LocalDate;
import java.util.Optional;

/** Sans date, toutes les correspondances (historique compris) ; avec une date, celles en vigueur ce jour-là. */
public record ListerCorrespondancesRequete(LocataireId locataire, CatalogueId catalogue,
                                           Optional<LocalDate> enVigueurLe, Pagination pagination) {
}
