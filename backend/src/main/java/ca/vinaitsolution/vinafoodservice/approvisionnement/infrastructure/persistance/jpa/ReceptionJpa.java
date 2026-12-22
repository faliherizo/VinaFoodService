package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code approvisionnement.reception} (ADR 0130, 0189) : insérée par {@code persist} ; son suivi n'est écrit que par une
 * mise à jour HQL conditionnelle sur la version lue, qui ne cite que les colonnes que le rôle applicatif peut modifier.
 */
@Entity
@Table(schema = "approvisionnement", name = "reception")
@IdClass(ReceptionJpa.Cle.class)
public class ReceptionJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID commandeId;

    private String bonLivraison;

    private LocalDate livreeLe;

    private String etat;

    private long version;

    private String commenceePar;

    private Instant commenceeLe;

    private String modifiePar;

    private Instant modifieLe;

    private String attesteePar;

    private Instant attesteeLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Numéro du bon de livraison et jour de la livraison. */
    public record Bon(String numero, LocalDate livreLe) {
    }

    /** État, version, auteur et instant du début de la réception. */
    public record Debut(String etat, long version, String par, Instant le) {
    }

    protected ReceptionJpa() {
    }

    /** Réception commencée : la commencer est aussi sa dernière modification. */
    public ReceptionJpa(Cle cle, UUID commandeId, Bon bon, Debut debut) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.commandeId = commandeId;
        this.bonLivraison = bon.numero();
        this.livreeLe = bon.livreLe();
        this.etat = debut.etat();
        this.version = debut.version();
        this.commenceePar = debut.par();
        this.commenceeLe = debut.le();
        this.modifiePar = debut.par();
        this.modifieLe = debut.le();
    }

    public UUID id() {
        return id;
    }

    public Bon bon() {
        return new Bon(bonLivraison, livreeLe);
    }

    public String etat() {
        return etat;
    }

    public long version() {
        return version;
    }

    public String commenceePar() {
        return commenceePar;
    }

    public Instant commenceeLe() {
        return commenceeLe;
    }

    public String modifiePar() {
        return modifiePar;
    }

    public Instant modifieLe() {
        return modifieLe;
    }

    /** Nul tant que la réception est en cours. */
    public String attesteePar() {
        return attesteePar;
    }

    public Instant attesteeLe() {
        return attesteeLe;
    }
}
