package ca.vinaitsolution.vinafoodservice.prevision.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Popularité relative d'un repas d'un site (VF-17, EF-23) : jour de référence (aujourd'hui par défaut) et types de plat offerts
 * ensemble (vide : la configuration la plus observée).
 */
public record EstimerPopulariteRequete(LocataireId locataire, SiteId site, TypeRepasId typeRepas, Optional<LocalDate> jour,
                                       Set<TypePlatId> typesPlat) {

    public EstimerPopulariteRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(typeRepas, "typeRepas");
        Objects.requireNonNull(jour, "jour");
        typesPlat = Set.copyOf(typesPlat);
    }
}
