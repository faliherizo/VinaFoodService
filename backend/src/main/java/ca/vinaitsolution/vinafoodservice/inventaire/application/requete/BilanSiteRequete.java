package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Optional;

/** Bilan des entrées et des utilisations d'un site sur des jours du au, inclus (EF-35) ; par défaut les 30 derniers jours. */
public record BilanSiteRequete(LocataireId locataire, SiteId site, Optional<LocalDate> du, Optional<LocalDate> au, Pagination pagination) {
}
