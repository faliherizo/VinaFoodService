package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code organisation.installation} (ADR 0009) : insérée à la création, puis écrite par mise à jour conditionnelle sur la
 * version lue (ADR 0040) ; le code et le type ne sont jamais réécrits.
 */
@Entity
@Table(schema = "organisation", name = "installation")
@IdClass(InstallationJpa.Cle.class)
public class InstallationJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Embedded
    private DescriptionJpa description;

    @Embedded
    private Implantation implantation;

    @Column(name = "type_installation_id", updatable = false)
    private UUID typeId;

    @Embedded
    private Revision revision;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Période d'activité, fuseau, région et capacité facultatives. */
    @Embeddable
    public record Implantation(@Column(name = "active_du", nullable = false, updatable = false) LocalDate activeDu,
                               @Column(name = "active_au") LocalDate activeAu, @Column(nullable = false) String fuseau,
                               @Column(name = "region_id") UUID regionId, Integer capacite) {
    }

    /** Version, auteur (absent avant le suivi des versions) et instant de la version courante. */
    @Embeddable
    public record Revision(@Column(nullable = false) long version, @Column(name = "modifie_par") String modifiePar,
                           @Column(name = "modifie_le", nullable = false) Instant modifieLe) {
    }

    /** Implantation et type facultatif. */
    public record Situation(Implantation implantation, UUID typeId) {
    }

    protected InstallationJpa() {
    }

    public InstallationJpa(Cle cle, DescriptionJpa description, Situation situation, Revision revision) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.description = description;
        this.implantation = situation.implantation();
        this.typeId = situation.typeId();
        this.revision = revision;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public DescriptionJpa description() {
        return description;
    }

    public Implantation implantation() {
        return implantation;
    }

    public UUID typeId() {
        return typeId;
    }

    public Revision revision() {
        return revision;
    }
}
