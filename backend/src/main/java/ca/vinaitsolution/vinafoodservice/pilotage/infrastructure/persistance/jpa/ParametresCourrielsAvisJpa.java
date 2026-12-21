package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code pilotage.parametres_courriels_avis} (ADR 0009) : plafond quotidien du tenant (VF-59). */
@Entity
@Table(schema = "pilotage", name = "parametres_courriels_avis")
public class ParametresCourrielsAvisJpa {

    @Id
    private UUID locataireId;

    private int plafondQuotidien;

    private String modifiePar;

    private Instant modifieLe;

    protected ParametresCourrielsAvisJpa() {
    }

    public ParametresCourrielsAvisJpa(UUID locataireId, int plafondQuotidien, String modifiePar, Instant modifieLe) {
        this.locataireId = locataireId;
        this.plafondQuotidien = plafondQuotidien;
        this.modifiePar = modifiePar;
        this.modifieLe = modifieLe;
    }

    public int plafondQuotidien() {
        return plafondQuotidien;
    }
}
