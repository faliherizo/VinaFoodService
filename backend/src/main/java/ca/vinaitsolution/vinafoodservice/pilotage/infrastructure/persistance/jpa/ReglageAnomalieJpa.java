package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code pilotage.reglage_anomalie} (ADR 0009) : réglage d'un type d'anomalie du tenant. */
@Entity
@Table(schema = "pilotage", name = "reglage_anomalie")
@IdClass(ReglageAnomalieJpa.Cle.class)
public class ReglageAnomalieJpa {

    @Id
    private UUID locataireId;

    @Id
    private String type;

    private boolean actif;

    private int seuil;

    private int fenetre;

    /** Clé composée. */
    public record Cle(UUID locataireId, String type) implements Serializable {
    }

    protected ReglageAnomalieJpa() {
    }

    public ReglageAnomalieJpa(Cle cle, boolean actif, int seuil, int fenetre) {
        this.locataireId = cle.locataireId();
        this.type = cle.type();
        this.actif = actif;
        this.seuil = seuil;
        this.fenetre = fenetre;
    }

    public String type() {
        return type;
    }

    public boolean actif() {
        return actif;
    }

    public int seuil() {
        return seuil;
    }

    public int fenetre() {
        return fenetre;
    }
}
