package ca.vinaitsolution.vinafoodservice.finance.application.critere;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;

/** Jours (bornes incluses) et sites lus ; au plus 200 sites. */
public record CriteresFenetre(LocalDate du, LocalDate au, Set<SiteId> sites) {

    public CriteresFenetre {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        sites = Set.copyOf(sites);
    }
}
