package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/** Entité JPA de {@code traiteur.forfait_type} (ADR 0176) : forfait par personne d'un type de service, remplacé en bloc avec les autres. */
@Entity
@Table(schema = "traiteur", name = "forfait_type")
@IdClass(ForfaitTypeJpa.Cle.class)
public class ForfaitTypeJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID typeTraiteurId;

    private BigDecimal montantParPersonne;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected ForfaitTypeJpa() {
    }

    public ForfaitTypeJpa(Cle cle, UUID typeTraiteurId, BigDecimal montantParPersonne) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.typeTraiteurId = typeTraiteurId;
        this.montantParPersonne = montantParPersonne;
    }

    public UUID typeTraiteurId() {
        return typeTraiteurId;
    }

    public BigDecimal montantParPersonne() {
        return montantParPersonne;
    }
}
