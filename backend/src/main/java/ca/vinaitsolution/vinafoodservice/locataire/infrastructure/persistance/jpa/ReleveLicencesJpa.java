package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Relevé quotidien des licences (ADR 0114), en ajout seul : jamais chargé, écrit et projeté par {@code ReleveLicencesDepot}. */
@Entity
@Immutable
@Table(schema = "locataire", name = "releve_licences")
@IdClass(ReleveLicencesJpa.Cle.class)
public class ReleveLicencesJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private LocalDate jour;

    @Column(name = "utilisateurs_actifs", nullable = false)
    private long utilisateursActifs;

    @Column(name = "sites_actifs", nullable = false)
    private long sitesActifs;

    @Column(name = "releve_le", nullable = false)
    private Instant releveLe;

    /** Clé composée : un relevé par tenant et par jour. */
    public record Cle(UUID locataireId, LocalDate jour) implements Serializable {
    }

    protected ReleveLicencesJpa() {
    }
}
