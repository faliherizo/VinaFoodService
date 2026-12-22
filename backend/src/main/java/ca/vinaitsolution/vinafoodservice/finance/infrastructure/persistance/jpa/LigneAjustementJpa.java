package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.UUID;

/**
 * Entité JPA de {@code finance.ligne_ajustement} (ADR 0189) : ligne figée d'une demande, en cours tant que sa demande n'est pas
 * refusée : l'index unique partiel {@code ligne_ajustement_en_cours_uk} refuse une seconde ligne en cours de la même facture
 * (ADR 0169). Jamais chargée ni modifiée en session : écrite par des instructions HQL, lue par projection.
 */
@Entity
@Table(schema = "finance", name = "ligne_ajustement")
@IdClass(LigneAjustementJpa.Cle.class)
public class LigneAjustementJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID demandeId;

    @Id
    private int rang;

    private UUID denreeId;

    private String designation;

    private BigDecimal ecart;

    private BigDecimal prixConvenu;

    private String sourcePrix;

    private BigDecimal prixFacture;

    private BigDecimal quantiteFacturee;

    private BigDecimal quantiteRecue;

    private BigDecimal ecartPrix;

    private BigDecimal ecartQuantite;

    private UUID factureId;

    private boolean enCours;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID demandeId, int rang) implements Serializable {
    }

    protected LigneAjustementJpa() {
    }
}
