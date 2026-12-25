package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.demande_ajustement} (ADR 0189) : demande de crédit ou de charge ; le suivi s'écrit sur la version
 * lue, limité aux colonnes accordées. Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue par
 * projection.
 */
@Entity
@Table(schema = "finance", name = "demande_ajustement")
@IdClass(DemandeAjustementJpa.Cle.class)
public class DemandeAjustementJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private String numero;

    private String nature;

    private UUID factureId;

    private UUID fournisseurId;

    private UUID siteId;

    private String devise;

    private BigDecimal montant;

    private String motif;

    private String etat;

    private long version;

    private String prepareePar;

    private Instant prepareeLe;

    private String modifiePar;

    private Instant modifieLe;

    private String emisePar;

    private Instant emiseLe;

    private String reponsePar;

    private Instant reponseLe;

    private String reponseCanal;

    private String motifRefus;

    private BigDecimal reponseMontantAccepte;

    private String regleePar;

    private Instant regleeLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected DemandeAjustementJpa() {
    }
}
