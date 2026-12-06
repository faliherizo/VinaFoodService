package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code integration.connecteur_fournisseur} (ADR 0009) : réglage versionné, sans secret (nom de sa référence seulement). */
@Entity
@Table(schema = "integration", name = "connecteur_fournisseur")
@IdClass(ConnecteurJpa.Cle.class)
public class ConnecteurJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "fournisseur_id")
    private UUID fournisseurId;

    @Column(nullable = false)
    private String protocole;

    private String adresse;

    @Column(name = "secret_reference")
    private String secretReference;

    @Column(nullable = false)
    private String capacites;

    @Column(name = "frequence_heures", nullable = false)
    private int frequenceHeures;

    @Column(nullable = false)
    private boolean actif;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée : tenant et fournisseur. */
    public record Cle(UUID locataireId, UUID fournisseurId) implements Serializable {
    }

    /** Stratégie, adresse, référence du secret, échanges (« AVIS,BONS,PRIX »), fréquence et activation. */
    public record Reglage(String protocole, String adresse, String secretReference, String capacites, int frequenceHeures,
                          boolean actif) {
    }

    /** Version écrite, auteur (sujet) et instant. */
    public record Revision(long version, String par, Instant le) {
    }

    protected ConnecteurJpa() {
    }

    public ConnecteurJpa(Cle cle, Reglage reglage, Revision revision) {
        this.locataireId = cle.locataireId();
        this.fournisseurId = cle.fournisseurId();
        regler(reglage, revision);
    }

    public final void regler(Reglage reglage, Revision revision) {
        this.protocole = reglage.protocole();
        this.adresse = reglage.adresse();
        this.secretReference = reglage.secretReference();
        this.capacites = reglage.capacites();
        this.frequenceHeures = reglage.frequenceHeures();
        this.actif = reglage.actif();
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    public Cle cle() {
        return new Cle(locataireId, fournisseurId);
    }

    public Reglage reglage() {
        return new Reglage(protocole, adresse, secretReference, capacites, frequenceHeures, actif);
    }

    public Revision revision() {
        return new Revision(version, modifiePar, modifieLe);
    }
}
