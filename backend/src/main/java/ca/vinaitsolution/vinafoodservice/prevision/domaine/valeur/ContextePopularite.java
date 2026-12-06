package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Ce qu'une stratégie de popularité connaît d'un repas à estimer (VF-17) : le site, le jour de référence, les types offerts
 * ensemble, les contingents présents ce jour-là, l'historique observé et les réglages du tenant.
 */
public record ContextePopularite(SiteId site, LocalDate jour, ChoixOfferts configuration, PresencesReference presences,
                                 HistoriquePopularite historique, Reglage reglage) {

    /** Saison et minimum d'observations du tenant. */
    public record Reglage(EcartSaison saison, MinimumPopularite minimum) {

        public Reglage {
            Objects.requireNonNull(saison, "saison");
            Objects.requireNonNull(minimum, "minimum");
        }
    }

    public ContextePopularite {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(presences, "presences");
        Objects.requireNonNull(historique, "historique");
        Objects.requireNonNull(reglage, "reglage");
    }
}
