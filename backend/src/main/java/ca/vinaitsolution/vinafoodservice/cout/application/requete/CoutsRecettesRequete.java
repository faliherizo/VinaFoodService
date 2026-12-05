package ca.vinaitsolution.vinafoodservice.cout.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.time.LocalDate;
import java.util.Optional;

/** Coûts des recettes actives à un site et à une date des prix (le jour de l'horloge si absente), par page et type de plat. */
public record CoutsRecettesRequete(LocataireId locataire, SiteId site, Optional<LocalDate> jour, Optional<TypePlatId> typePlat,
                                   Pagination pagination) {
}
