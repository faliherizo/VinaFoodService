package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Préfacture (ADR 0021) : tenant désigné par {@code locataire_facture}, lignes et taxes en JSON. */
@Entity
@Table(schema = "plateforme", name = "prefacture")
public class PrefactureJpa {

    @Id
    @Column(name = "prefacture_id")
    private UUID prefactureId;

    @Column(nullable = false, updatable = false)
    private String periode;

    @Column(name = "locataire_facture", nullable = false, updatable = false)
    private UUID locataireFacture;

    @Column(name = "code_locataire", nullable = false, updatable = false)
    private String codeLocataire;

    @Column(name = "nom_locataire", nullable = false, updatable = false)
    private String nomLocataire;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String lignes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String taxes;

    @Column(name = "sous_total", nullable = false)
    private BigDecimal sousTotal;

    @Column(nullable = false)
    private BigDecimal total;

    @Column(name = "validee_par")
    private String valideePar;

    @Column(name = "validee_le")
    private Instant valideeLe;

    protected PrefactureJpa() {
    }

    public PrefactureJpa(UUID prefactureId, Entete entete, Detail detail, Validation validation) {
        this.prefactureId = prefactureId;
        this.periode = entete.periode();
        this.locataireFacture = entete.locataire();
        this.codeLocataire = entete.code();
        this.nomLocataire = entete.nom();
        this.lignes = detail.lignes();
        this.taxes = detail.taxes();
        this.sousTotal = detail.sousTotal();
        this.total = detail.total();
        this.valideePar = validation.par();
        this.valideeLe = validation.le();
    }

    public UUID prefactureId() {
        return prefactureId;
    }

    public Entete entete() {
        return new Entete(periode, locataireFacture, codeLocataire, nomLocataire);
    }

    public Detail detail() {
        return new Detail(lignes, taxes, sousTotal, total);
    }

    public Validation validation() {
        return new Validation(valideePar, valideeLe);
    }

    /** Période et tenant facturé. */
    public record Entete(String periode, UUID locataire, String code, String nom) {
    }

    /** Lignes et taxes (JSON), sous-total et total. */
    public record Detail(String lignes, String taxes, BigDecimal sousTotal, BigDecimal total) {
    }

    /** Validation ; colonnes nulles tant que la préfacture est un brouillon. */
    public record Validation(String par, Instant le) {
    }
}
