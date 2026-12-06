package ca.vinaitsolution.vinafoodservice.production.application.critere;

import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;

/** Site et période (du … au … inclus) d'une lecture du registre des pertes. */
public record CriteresPertes(SiteId site, LocalDate du, LocalDate au) {

    public CriteresPertes {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
    }
}
