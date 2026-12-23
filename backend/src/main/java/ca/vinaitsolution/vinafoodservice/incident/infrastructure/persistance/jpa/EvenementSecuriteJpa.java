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

/** Événement de sécurité : clé (tenant, identifiant), facteurs de la détection ; rubriques et rapport en JSON. */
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

    @Column(name = "nombre_constate")
    private Long nombreConstate;

    @Column(name = "seuil_applique")
    private Integer seuilApplique;

    @Column(name = "fenetre_minutes")
    private Integer fenetreMinutes;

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

    /** Facteurs de la détection (ADR 0196) : tous nuls pour un événement consigné avant leur publication. */
    public record Facteurs(Long nombre, Integer seuil, Integer fenetreMinutes) {

        public static final Facteurs AUCUN = new Facteurs(null, null, null);
    }

    /** Contenu : rubriques, rapport et clôture (nuls tant que l'événement est ouvert). */
    public record Contenu(String rubriques, String rapport, Instant closLe) {
    }

    protected EvenementSecuriteJpa() {
    }

    public EvenementSecuriteJpa(Cle cle, Origine origine, Facteurs facteurs, Contenu contenu) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.nature = origine.nature();
        this.acteurEnCause = origine.acteurEnCause();
        this.signaleLe = origine.signaleLe();
        this.nombreConstate = facteurs.nombre();
        this.seuilApplique = facteurs.seuil();
        this.fenetreMinutes = facteurs.fenetreMinutes();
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

    public Facteurs facteurs() {
        return new Facteurs(nombreConstate, seuilApplique, fenetreMinutes);
    }

    public Contenu contenu() {
        return new Contenu(rubriques, rapport, closLe);
    }
}
