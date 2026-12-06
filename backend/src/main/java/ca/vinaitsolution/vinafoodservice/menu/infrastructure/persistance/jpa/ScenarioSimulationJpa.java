package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Entité JPA de {@code menu.scenario_simulation} (ADR 0009, 0151) : scénarios de simulation, en ajout seul. */
@Entity
@Immutable
@Table(schema = "menu", name = "scenario_simulation")
@IdClass(ScenarioSimulationJpa.Cle.class)
public class ScenarioSimulationJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(name = "cycle_id", nullable = false)
    private UUID cycleId;

    @Embedded
    private Definition definition;

    @Column(name = "cree_par", nullable = false)
    private String creePar;

    @Column(name = "cree_le", nullable = false)
    private Instant creeLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Nom, premier jour, nombre de jours et variations (tableau JSON). */
    @Embeddable
    public record Definition(String nom, @Column(name = "date_debut") LocalDate dateDebut, int jours,
                             @JdbcTypeCode(SqlTypes.JSON) String variations) {
    }

    /** Sujet de l'auteur et instant. */
    public record Creation(String par, Instant le) {
    }

    protected ScenarioSimulationJpa() {
    }

    public ScenarioSimulationJpa(Cle cle, UUID cycleId, Definition definition, Creation creation) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.cycleId = cycleId;
        this.definition = definition;
        this.creePar = creation.par();
        this.creeLe = creation.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public UUID cycleId() {
        return cycleId;
    }

    public Definition definition() {
        return definition;
    }

    public Creation creation() {
        return new Creation(creePar, creeLe);
    }
}
