package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Entité JPA de {@code approvisionnement.commande} (ADR 0009), lue seulement : les écritures sont natives et conditionnelles sur la version lue (ADR 0040). */
@Entity
@Table(schema = "approvisionnement", name = "commande")
@IdClass(CommandeJpa.Cle.class)
public class CommandeJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "numero", nullable = false)
    private String numero;

    @Column(name = "site_id", nullable = false)
    private UUID siteId;

    @Column(name = "fournisseur_id", nullable = false)
    private UUID fournisseurId;

    @Column(name = "periode_du", nullable = false)
    private LocalDate periodeDu;

    @Column(name = "periode_au", nullable = false)
    private LocalDate periodeAu;

    @Column(name = "livraison_le", nullable = false)
    private LocalDate livraisonLe;

    @Column(name = "etat", nullable = false)
    private String etat;

    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "prepare_par", nullable = false)
    private String preparePar;

    @Column(name = "prepare_le", nullable = false)
    private Instant prepareLe;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    @Column(name = "soumis_par")
    private String soumisPar;

    @Column(name = "soumis_le")
    private Instant soumisLe;

    @Column(name = "decide_par")
    private String decidePar;

    @Column(name = "decide_le")
    private Instant decideLe;

    @Column(name = "commentaire_retour")
    private String commentaireRetour;

    @Column(name = "envoyee_le")
    private Instant envoyeeLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected CommandeJpa() {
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

    public UUID siteId() {
        return siteId;
    }

    public UUID fournisseurId() {
        return fournisseurId;
    }

    public LocalDate periodeDu() {
        return periodeDu;
    }

    public LocalDate periodeAu() {
        return periodeAu;
    }

    public LocalDate livraisonLe() {
        return livraisonLe;
    }

    public String etat() {
        return etat;
    }

    public long version() {
        return version;
    }

    public String preparePar() {
        return preparePar;
    }

    public Instant prepareLe() {
        return prepareLe;
    }

    public String modifiePar() {
        return modifiePar;
    }

    public Instant modifieLe() {
        return modifieLe;
    }

    public String soumisPar() {
        return soumisPar;
    }

    public Instant soumisLe() {
        return soumisLe;
    }

    public String decidePar() {
        return decidePar;
    }

    public Instant decideLe() {
        return decideLe;
    }

    public String commentaireRetour() {
        return commentaireRetour;
    }

    public Instant envoyeeLe() {
        return envoyeeLe;
    }
}
