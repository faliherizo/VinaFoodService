package ca.vinaitsolution.vinafoodservice.prevision.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Portions en surplus encore utilisables au site, par mets (couche anticorruption vers la production, VF-18, EF-45) : les surplus
 * inscrits au plus tard ce jour, dont la date limite n'est pas passée, hors ceux du repas lui-même. Un mets sans surplus est absent.
 */
public interface SurplusUtilisables {

    Map<RecetteId, BigDecimal> portions(LocataireId locataire, Demande demande);

    /** Site, jour et type du repas à produire, et les mets visés. */
    record Demande(SiteId site, LocalDate jour, TypeRepasId repas, Set<RecetteId> recettes) {

        public Demande {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(repas, "repas");
            recettes = Set.copyOf(recettes);
        }
    }
}
