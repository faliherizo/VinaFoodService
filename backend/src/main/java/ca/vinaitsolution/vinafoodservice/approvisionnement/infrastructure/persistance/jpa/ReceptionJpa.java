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

    private int rang;

    private String reliquat;

    private String reliquatSoldePar;

    private Instant reliquatSoldeLe;

    private String motifSolde;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Numéro du bon de livraison, jour de la livraison et rang de la livraison dans la commande (1 pour la première, VF-91). */
    public record Bon(String numero, LocalDate livreLe, int rang) {

        /** Bon de la première livraison. */
        public Bon(String numero, LocalDate livreLe) {
            this(numero, livreLe, 1);
        }
    }

    /** Reliquat de la réception attestée (VF-91) : AUCUN, ATTENDU ou SOLDE, et son solde (nuls tant qu'il n'est pas soldé). */
    public record Reliquat(String etat, String motif, String par, Instant le) {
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
        this.rang = bon.rang();
        this.reliquat = "AUCUN";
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

    public UUID commandeId() {
        return commandeId;
    }

    public Bon bon() {
        return new Bon(bonLivraison, livreeLe, rang);
    }

    public Reliquat reliquat() {
        return new Reliquat(reliquat, motifSolde, reliquatSoldePar, reliquatSoldeLe);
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
