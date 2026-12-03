package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.UUID;

/** Taxe de la plateforme (ADR 0021). */
@Entity
@Table(schema = "plateforme", name = "taxe")
public class TaxeJpa {

    @Id
    @Column(name = "taxe_id")
    private UUID taxeId;

    @Column(nullable = false, updatable = false)
    private String code;

    @Column(nullable = false)
    private String libelle;

    @Column(nullable = false)
    private BigDecimal taux;

    @Column(nullable = false)
    private int ordre;

    @Column(name = "active", nullable = false)
    private boolean estActive;

    protected TaxeJpa() {
    }

    public TaxeJpa(UUID taxeId, String code, Contenu contenu) {
        this.taxeId = taxeId;
        this.code = code;
        this.libelle = contenu.libelle();
        this.taux = contenu.taux();
        this.ordre = contenu.ordre();
        this.estActive = contenu.estActive();
    }

    public UUID taxeId() {
        return taxeId;
    }

    public String code() {
        return code;
    }

    public Contenu contenu() {
        return new Contenu(libelle, taux, ordre, estActive);
    }

    /** Colonnes modifiables. */
    public record Contenu(String libelle, BigDecimal taux, int ordre, boolean estActive) {
    }
}
