package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.springframework.data.domain.Persistable;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code pilotage.accuse_alerte} (ADR 0009), en ajout seul : un accusé n'est jamais modifié. */
@Entity
@Table(schema = "pilotage", name = "accuse_alerte")
@IdClass(AccuseAlerteJpa.Cle.class)
public class AccuseAlerteJpa implements Persistable<AccuseAlerteJpa.Cle> {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private String cle;

    private UUID siteId;

    private String etat;

    private String motif;

    private String accusePar;

    private Instant accuseLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Alerte accusée : clé, site, état et motif (nul si aucun). */
    public record Accuse(String cle, UUID siteId, String etat, String motif) {
    }

    /** Auteur (sujet) et instant. */
    public record Trace(String par, Instant le) {
    }

    protected AccuseAlerteJpa() {
    }

    public AccuseAlerteJpa(Cle identite, Accuse accuse, Trace trace) {
        this.locataireId = identite.locataireId();
        this.id = identite.id();
        this.cle = accuse.cle();
        this.siteId = accuse.siteId();
        this.etat = accuse.etat();
        this.motif = accuse.motif();
        this.accusePar = trace.par();
        this.accuseLe = trace.le();
    }

    public String cle() {
        return cle;
    }

    public String etat() {
        return etat;
    }

    @Override
    public Cle getId() {
        return new Cle(locataireId, id);
    }

    /** Toujours une insertion : la table est en ajout seul (aucun UPDATE accordé). */
    @Override
    public boolean isNew() {
        return true;
    }
}
