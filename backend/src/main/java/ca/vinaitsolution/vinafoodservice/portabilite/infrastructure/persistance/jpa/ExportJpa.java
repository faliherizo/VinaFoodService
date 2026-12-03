package ca.vinaitsolution.vinafoodservice.portabilite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Demande d'export consignée : clé (tenant, identifiant), ajout seul. */
@Entity
@Table(schema = "portabilite", name = "export")
@IdClass(ExportJpa.Cle.class)
public class ExportJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false)
    private String acteur;

    @Column(nullable = false)
    private String motif;

    @Column(name = "demandee_le", nullable = false)
    private Instant demandeeLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Acteur et motif de la demande. */
    public record Demande(String acteur, String motif) {
    }

    protected ExportJpa() {
    }

    public ExportJpa(Cle cle, Demande demande, Instant demandeeLe) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.acteur = demande.acteur();
        this.motif = demande.motif();
        this.demandeeLe = demandeeLe;
    }

    public UUID id() {
        return id;
    }

    public String acteur() {
        return acteur;
    }

    public String motif() {
        return motif;
    }

    public Instant demandeeLe() {
        return demandeeLe;
    }
}
