package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.facture} (ADR 0189) : facture fournisseur, en ajout seul ; numéro unique chez le fournisseur
 * ({@code facture_numero_uk}). Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Table(schema = "finance", name = "facture")
@IdClass(FactureJpa.Cle.class)
public class FactureJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private String numero;

    private LocalDate dateFacture;

    private UUID fournisseurId;

    private String fournisseurNom;

    private UUID siteId;

    private UUID commandeId;

    private String commandeNumero;

    private String devise;

    private String saisiePar;

    private Instant saisieLe;

    private String deviseTenue;

    private BigDecimal taux;

    private LocalDate tauxDateEffet;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected FactureJpa() {
    }
}
