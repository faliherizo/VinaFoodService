package ca.vinaitsolution.vinafoodservice.inventaire.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Optional;

/** Mouvements d'un site, filtrés par denrée et par jours (au fuseau du site), du plus récent au plus ancien. */
public record MouvementsSiteRequete(LocataireId locataire, SiteId site, Filtre filtre, Pagination pagination) {

    /** Denrée et jours du au, inclus. */
    public record Filtre(Optional<DenreeId> denree, Optional<LocalDate> du, Optional<LocalDate> au) {
    }
}
