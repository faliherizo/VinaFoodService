package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.ecriture} (ADR 0189) : écriture du journal financier, en ajout seul et unique par fait, nature et
 * site (ADR 0160) : {@code on conflict do nothing}. Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue
 * par projection.
 */
@Entity
@Immutable
@Table(schema = "finance", name = "ecriture")
@IdClass(EcritureJpa.Cle.class)
public class EcritureJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID siteId;

    private LocalDate dateEffet;

    private String nature;

    private BigDecimal montant;

    private String devise;

    private String source;

    private UUID faitId;

    private String reference;

    private UUID commandeId;

    private UUID factureId;

    private String inscritePar;

    private Instant inscriteLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected EcritureJpa() {
    }
}
