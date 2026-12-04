package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Ce qui se modifie d'un site (VF-01d) : son nom, son fuseau horaire, sa région et sa capacité. Le code, le type et la période
 * d'activité n'en font pas partie : le code identifie le site pour les équipes, la période ne change que par la fermeture.
 */
public record ReglageSite(NomStructure nom, FuseauHoraire fuseau, Optional<RegionId> region, Optional<Capacite> capacite) {
    public ReglageSite {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(fuseau, "fuseau");
        Objects.requireNonNull(region, "region");
        Objects.requireNonNull(capacite, "capacite");
    }
}
