package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code pilotage.reglage_alerte} (ADR 0009) : réglage d'un type d'alerte du tenant. */
@Entity
@Table(schema = "pilotage", name = "reglage_alerte")
@IdClass(ReglageAlerteJpa.Cle.class)
public class ReglageAlerteJpa {

    @Id
    private UUID locataireId;

    @Id
    private String type;

    private boolean actif;

    private int seuil;

    /** Clé composée. */
    public record Cle(UUID locataireId, String type) implements Serializable {
    }

    protected ReglageAlerteJpa() {
    }

    public ReglageAlerteJpa(Cle cle, boolean actif, int seuil) {
        this.locataireId = cle.locataireId();
        this.type = cle.type();
        this.actif = actif;
        this.seuil = seuil;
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
}
