package ca.vinaitsolution.vinafoodservice.retention.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Demande de disposition (MT-08 c) : clé (tenant, identifiant), approbation renseignée une seule fois. */
@Entity
@Table(schema = "retention", name = "disposition")
@IdClass(DispositionJpa.Cle.class)
public class DispositionJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false, updatable = false)
    private String categorie;

    @Column(name = "demandee_par", nullable = false, updatable = false)
    private String demandeePar;

    @Column(name = "demandee_le", nullable = false, updatable = false)
    private Instant demandeeLe;

    @Column(name = "approuvee_par")
    private String approuveePar;

    @Column(name = "approuvee_le")
    private Instant approuveeLe;

    private Integer volume;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Demande : catégorie, demandeur, moment. */
    public record Demande(String categorie, String par, Instant le) {
    }

    /** Approbation : approbateur, moment, volume détruit. */
    public record Approbation(String par, Instant le, int volume) {
    }

    protected DispositionJpa() {
    }

    public DispositionJpa(Cle cle, Demande demande) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.categorie = demande.categorie();
        this.demandeePar = demande.par();
        this.demandeeLe = demande.le();
    }

    public void approuver(Approbation approbation) {
        this.approuveePar = approbation.par();
        this.approuveeLe = approbation.le();
        this.volume = approbation.volume();
    }

    public Cle cle() {
        return new Cle(locataireId, id);
    }

    public Demande demande() {
        return new Demande(categorie, demandeePar, demandeeLe);
    }

    /** Approbation si elle a eu lieu, sinon {@code null} (lu par le mappeur seulement). */
    public Approbation approbation() {
        return approuveePar == null ? null : new Approbation(approuveePar, approuveeLe, volume);
    }
}
