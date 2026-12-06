package ca.vinaitsolution.vinafoodservice.prevision.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Quantités recommandées des mets d'un repas d'un site (VF-18, EF-25) : jour (aujourd'hui par défaut) et mets demandés en plus de
 * ceux du menu approuvé (ceux déjà planifiés à la production, par exemple), dans leur ordre.
 */
public record RecommanderQuantitesRequete(LocataireId locataire, SiteId site, TypeRepasId typeRepas, Optional<LocalDate> jour,
                                          List<RecetteId> recettes) {

    public RecommanderQuantitesRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(typeRepas, "typeRepas");
        Objects.requireNonNull(jour, "jour");
        recettes = List.copyOf(recettes);
    }
}
