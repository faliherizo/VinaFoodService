package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

/**
 * Instants qui bornent une journée au fuseau du tenant (VF-51) : un mouvement d'inventaire est horodaté, un rapport se demande en
 * jours. Le fuseau est celui de l'horloge du logiciel, pas celui de chaque site (point ouvert de VF-24 et VF-51).
 */
public record BornesJournee(ZoneId fuseau) {

    public BornesJournee {
        Objects.requireNonNull(fuseau, "fuseau");
    }

    /** Premier instant du jour. */
    public Instant debutDu(LocalDate jour) {
        return jour.atStartOfDay(fuseau).toInstant();
    }

    /** Premier instant du lendemain : la journée finit juste avant. */
    public Instant finDu(LocalDate jour) {
        return debutDu(jour.plusDays(1));
    }
}
