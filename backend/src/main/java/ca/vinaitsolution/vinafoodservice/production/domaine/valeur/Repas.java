package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;

/** Un repas d'un site : le site, le jour et le type de repas. */
public record Repas(SiteId site, LocalDate jour, TypeRepasId type) {

    public Repas {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(type, "type");
    }
}
