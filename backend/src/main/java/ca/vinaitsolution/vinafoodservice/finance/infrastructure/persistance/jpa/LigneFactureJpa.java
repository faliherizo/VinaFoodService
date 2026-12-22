package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.ligne_facture} (ADR 0189) : ligne d'une facture fournisseur et son montant dans la devise de tenue
 * (ADR 0172), en ajout seul. Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Immutable
@Table(schema = "finance", name = "ligne_facture")
@IdClass(LigneFactureJpa.Cle.class)
public class LigneFactureJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID factureId;

    @Id
    private int rang;

    private UUID denreeId;

    private String designation;

    private BigDecimal quantite;

    private BigDecimal prix;

    private BigDecimal montantTenue;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID factureId, int rang) implements Serializable {
    }

    protected LigneFactureJpa() {
    }
}
