package ca.vinaitsolution.vinafoodservice.locataire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Optional;

/** Historique des relevés des licences d'un tenant (ENF-16), entre deux jours inclus et facultatifs, page par page. */
public record ListerRelevesLicencesRequete(LocataireId locataire, Optional<LocalDate> du, Optional<LocalDate> au, Pagination pagination) {
}
