package ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Événement de sécurité : clé (tenant, identifiant) ; rubriques et rapport en JSON. */
@Entity
@Table(schema = "incident", name = "evenement_securite")
@IdClass(EvenementSecuriteJpa.Cle.class)
public class EvenementSecuriteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false)
    private String nature;

    @Column(name = "acteur_en_cause", nullable = false)
    private String acteurEnCause;

    @Column(name = "signale_le", nullable = false)
    private Instant signaleLe;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String rubriques;

    @JdbcTypeCode(SqlTypes.JSON)
    private String rapport;

    @Column(name = "clos_le")
    private Instant closLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Origine de l'événement. */
    public record Origine(String nature, String acteurEnCause, Instant signaleLe) {
    }

    /** Contenu : rubriques, rapport et clôture (nuls tant que l'événement est ouvert). */
    public record Contenu(String rubriques, String rapport, Instant closLe) {
    }

    protected EvenementSecuriteJpa() {
    }

    public EvenementSecuriteJpa(Cle cle, Origine origine, Contenu contenu) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.nature = origine.nature();
        this.acteurEnCause = origine.acteurEnCause();
        this.signaleLe = origine.signaleLe();
        this.rubriques = contenu.rubriques();
        this.rapport = contenu.rapport();
        this.closLe = contenu.closLe();
    }

    public Cle cle() {
        return new Cle(locataireId, id);
    }

    public Origine origine() {
        return new Origine(nature, acteurEnCause, signaleLe);
    }

    public Contenu contenu() {
        return new Contenu(rubriques, rapport, closLe);
    }
}
