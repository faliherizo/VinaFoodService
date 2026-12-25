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

/**
 * Entité JPA de {@code approvisionnement.commande} (ADR 0009, 0189) : insérée par {@code persist} ; son suivi n'est écrit que par une
 * mise à jour HQL conditionnelle sur la version lue (ADR 0040), qui ne cite que les colonnes que le rôle applicatif peut modifier.
 */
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

    @Column(name = "avenant", nullable = false)
    private int avenant;

    @Column(name = "confirmee_par")
    private String confirmeePar;

    @Column(name = "confirmee_le")
    private Instant confirmeeLe;

    @Column(name = "confirmation_origine")
    private String confirmationOrigine;

    @Column(name = "annulee_par")
    private String annuleePar;

    @Column(name = "annulee_le")
    private Instant annuleeLe;

    @Column(name = "motif_annulation")
    private String motifAnnulation;

    @Column(name = "echec_courriel_le")
    private Instant echecCourrielLe;

    @Column(name = "echec_api_le")
    private Instant echecApiLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Numéro, site, fournisseur et état. */
    public record Entete(String numero, UUID siteId, UUID fournisseurId, String etat) {
    }

    /** Période des besoins et jour de livraison prévu. */
    public record Livraison(LocalDate periodeDu, LocalDate periodeAu, LocalDate livraisonLe) {
    }

    /** Version, auteur et instant de la préparation (aussi ceux de la dernière modification). */
    public record Preparation(long version, String par, Instant le) {
    }

    protected CommandeJpa() {
    }

    /** Commande préparée : ni soumission, ni décision, ni envoi. */
    public CommandeJpa(Cle cle, Entete entete, Livraison livraison, Preparation preparation) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.numero = entete.numero();
        this.siteId = entete.siteId();
        this.fournisseurId = entete.fournisseurId();
        this.etat = entete.etat();
        this.periodeDu = livraison.periodeDu();
        this.periodeAu = livraison.periodeAu();
        this.livraisonLe = livraison.livraisonLe();
        this.version = preparation.version();
        this.preparePar = preparation.par();
        this.prepareLe = preparation.le();
        this.modifiePar = preparation.par();
        this.modifieLe = preparation.le();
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

    public int avenant() {
        return avenant;
    }

    public String confirmeePar() {
        return confirmeePar;
    }

    public Instant confirmeeLe() {
        return confirmeeLe;
    }

    public String confirmationOrigine() {
        return confirmationOrigine;
    }

    public String annuleePar() {
        return annuleePar;
    }

    public Instant annuleeLe() {
        return annuleeLe;
    }

    public String motifAnnulation() {
        return motifAnnulation;
    }

    public Instant echecCourrielLe() {
        return echecCourrielLe;
    }

    public Instant echecApiLe() {
        return echecApiLe;
    }
}
