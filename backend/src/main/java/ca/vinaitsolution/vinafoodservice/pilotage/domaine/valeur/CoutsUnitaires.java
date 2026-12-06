package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/**
 * Coûts par portion d'un mets aux deux jours de référence (ADR 0128) : version de A aux prix de A, version de B aux prix de A,
 * version de B aux prix de B. Un coût absent (aucune version en vigueur ce jour-là) prend celui qui le précède dans cet ordre, ou
 * le suivant pour le premier : une variation n'est jamais attribuée à une version introuvable.
 */
public record CoutsUnitaires(Optional<CoutUnitaire> versionAPrixA, Optional<CoutUnitaire> versionBPrixA,
                             Optional<CoutUnitaire> versionBPrixB) {

    public CoutsUnitaires {
        Objects.requireNonNull(versionAPrixA, "versionAPrixA");
        Objects.requireNonNull(versionBPrixA, "versionBPrixA");
        Objects.requireNonNull(versionBPrixB, "versionBPrixB");
    }

    /** Une seule période : le coût de sa version à ses prix. */
    public static CoutsUnitaires dUnePeriode(Optional<CoutUnitaire> cout) {
        return new CoutsUnitaires(cout, Optional.empty(), Optional.empty());
    }

    public Optional<CoutUnitaire> periodeA() {
        return versionAPrixA.or(() -> versionBPrixA).or(() -> versionBPrixB);
    }

    public Optional<CoutUnitaire> versionBAuxPrixA() {
        return versionBPrixA.or(this::periodeA);
    }

    public Optional<CoutUnitaire> periodeB() {
        return versionBPrixB.or(this::versionBAuxPrixA);
    }
}
