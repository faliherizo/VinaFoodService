package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Tranche d'une période de rapport (VF-98, ADR 0207) : jours pendant lesquels le prestataire de chacun de ces sites ne change pas,
 * et ce prestataire (un site sans prestataire ces jours-là est absent de {@code prestataires}). Les faits d'une tranche se lisent
 * ensemble, par une requête groupée.
 */
public record Tranche(Periode periode, Set<UUID> sites, Map<UUID, UUID> prestataires) {

    public Tranche {
        Objects.requireNonNull(periode, "periode");
        sites = Set.copyOf(sites);
        prestataires = Map.copyOf(prestataires);
        if (!sites.containsAll(prestataires.keySet())) {
            throw new IllegalArgumentException("Un prestataire n'est attribué qu'à un site de la tranche");
        }
    }

    /** Toute la période, tous ces sites, sans attribution : la lecture d'avant VF-98. */
    public static Tranche entiere(Periode periode, Set<UUID> sites) {
        return new Tranche(periode, sites, Map.of());
    }

    /** Prestataire du site pendant la tranche ; vide sans prestataire ou sans attribution. */
    public Optional<UUID> prestataire(UUID site) {
        return Optional.ofNullable(prestataires.get(site));
    }

    /** Le jour est-il l'un de ceux de la tranche ? */
    public boolean contient(LocalDate jour) {
        return !jour.isBefore(periode.debut()) && !jour.isAfter(periode.fin());
    }
}
