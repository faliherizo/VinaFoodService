package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Tranche;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Lecture d'une tranche d'une période de rapport (VF-98, ADR 0207) : ses sites et ses jours, le jour de référence de la période
 * entière (coûts, valeur d'inventaire, ADR 0128) et la période lue (A, ou B en comparaison).
 */
public record LectureTranche(Tranche tranche, LocalDate reference, boolean enB) {

    public LectureTranche {
        Objects.requireNonNull(tranche, "tranche");
        Objects.requireNonNull(reference, "reference");
    }

    public Set<UUID> sites() {
        return tranche.sites();
    }

    public Periode jours() {
        return tranche.periode();
    }

    /** Jours de la tranche jusqu'au jour de référence inclus ; vide si la tranche commence après lui. */
    public Optional<Periode> joursJusquALaReference() {
        LocalDate debut = tranche.periode().debut();
        LocalDate fin = tranche.periode().fin();
        return reference.isBefore(debut) ? Optional.empty() : Optional.of(new Periode(debut, fin.isAfter(reference) ? reference : fin));
    }

    /** La tranche contient-elle le jour de référence (un stock à ce jour lui revient) ? */
    public boolean contientLaReference() {
        return tranche.contient(reference);
    }
}
