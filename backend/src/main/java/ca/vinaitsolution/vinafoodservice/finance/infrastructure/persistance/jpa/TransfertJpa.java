package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code finance.transfert} (ADR 0009), lue seulement : les écritures sont natives et conditionnelles sur la version lue (ADR 0040). */
@Entity
@Table(schema = "finance", name = "transfert")
@IdClass(TransfertJpa.Cle.class)
public class TransfertJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "numero", nullable = false)
    private String numero;

    @Column(name = "nature", nullable = false)
    private String nature;

    @Column(name = "site_emetteur_id", nullable = false)
    private UUID siteEmetteurId;

    @Column(name = "site_beneficiaire_id", nullable = false)
    private UUID siteBeneficiaireId;

    @Column(name = "type_charge_id", nullable = false)
    private UUID typeChargeId;

    @Column(name = "etat", nullable = false)
    private String etat;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "envoye_par", nullable = false)
    private String envoyePar;

    @Column(name = "envoye_le", nullable = false)
    private Instant envoyeLe;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    @Column(name = "decide_par")
    private String decidePar;

    @Column(name = "decide_le")
    private Instant decideLe;

    @Column(name = "motif_refus")
    private String motifRefus;

    @Column(name = "expedie_le")
    private Instant expedieLe;

    @Column(name = "recu_par")
    private String recuPar;

    @Column(name = "recu_le")
    private Instant recuLe;

    @Column(name = "motif_ecart")
    private String motifEcart;

    @Column(name = "annule_par")
    private String annulePar;

    @Column(name = "annule_le")
    private Instant annuleLe;

    @Column(name = "motif_annulation")
    private String motifAnnulation;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected TransfertJpa() {
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public String numero() {
        return numero;
    }

    public String nature() {
        return nature;
    }

    public UUID siteEmetteurId() {
        return siteEmetteurId;
    }

    public UUID siteBeneficiaireId() {
        return siteBeneficiaireId;
    }

    public UUID typeChargeId() {
        return typeChargeId;
    }

    public String etat() {
        return etat;
    }

    public long version() {
        return version;
    }

    public String envoyePar() {
        return envoyePar;
    }

    public Instant envoyeLe() {
        return envoyeLe;
    }

    public String modifiePar() {
        return modifiePar;
    }

    public Instant modifieLe() {
        return modifieLe;
    }

    public String decidePar() {
        return decidePar;
    }

    public Instant decideLe() {
        return decideLe;
    }

    public String motifRefus() {
        return motifRefus;
    }

    public Instant expedieLe() {
        return expedieLe;
    }

    public String recuPar() {
        return recuPar;
    }

    public Instant recuLe() {
        return recuLe;
    }

    public String motifEcart() {
        return motifEcart;
    }

    public String annulePar() {
        return annulePar;
    }

    public Instant annuleLe() {
        return annuleLe;
    }

    public String motifAnnulation() {
        return motifAnnulation;
    }
}
