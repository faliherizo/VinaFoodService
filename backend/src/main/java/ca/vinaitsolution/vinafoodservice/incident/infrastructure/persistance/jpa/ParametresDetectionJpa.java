package ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Règles de détection du tenant (ADR 0196), en lecture : une ligne au plus par tenant. L'écriture passe par le dépôt, conditionnelle
 * sur la version (ADR 0040).
 */
@Entity
@Table(schema = "incident", name = "seuils_detection")
public class ParametresDetectionJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "echecs_seuil", nullable = false)
    private int echecsSeuil;

    @Column(name = "echecs_fenetre_minutes", nullable = false)
    private int echecsFenetreMinutes;

    @Column(name = "exports_seuil", nullable = false)
    private int exportsSeuil;

    @Column(name = "exports_fenetre_minutes", nullable = false)
    private int exportsFenetreMinutes;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Seuil et fenêtre en minutes d'une règle. */
    public record Regle(int seuil, int fenetreMinutes) {
    }

    /** Version, auteur et instant de la dernière écriture. */
    public record Revision(long version, String par, Instant le) {
    }

    protected ParametresDetectionJpa() {
    }

    public ParametresDetectionJpa(UUID locataireId, Regle echecs, Regle exports, Revision revision) {
        this.locataireId = locataireId;
        this.echecsSeuil = echecs.seuil();
        this.echecsFenetreMinutes = echecs.fenetreMinutes();
        this.exportsSeuil = exports.seuil();
        this.exportsFenetreMinutes = exports.fenetreMinutes();
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public Regle echecs() {
        return new Regle(echecsSeuil, echecsFenetreMinutes);
    }

    public Regle exports() {
        return new Regle(exportsSeuil, exportsFenetreMinutes);
    }

    public Revision revision() {
        return new Revision(version, modifiePar, modifieLe);
    }
}
