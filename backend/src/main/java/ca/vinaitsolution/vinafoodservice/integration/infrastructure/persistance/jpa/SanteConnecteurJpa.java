package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code integration.sante_connecteur} : tenue par les échanges, hors de la version du réglage. */
@Entity
@Table(schema = "integration", name = "sante_connecteur")
@IdClass(ConnecteurJpa.Cle.class)
public class SanteConnecteurJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "fournisseur_id")
    private UUID fournisseurId;

    @Column(name = "dernier_succes")
    private Instant dernierSucces;

    @Column(name = "dernier_echec")
    private Instant dernierEchec;

    @Column(name = "dernier_code")
    private String dernierCode;

    @Column(name = "echecs_consecutifs", nullable = false)
    private int echecsConsecutifs;

    @Column(name = "ouvert_jusqua")
    private Instant ouvertJusqua;

    @Column(name = "prochain_tirage")
    private Instant prochainTirage;

    /** Champs de la santé ({@code null} : absent). */
    public record Etat(Instant dernierSucces, Instant dernierEchec, String dernierCode, int echecsConsecutifs, Instant ouvertJusqua,
                       Instant prochainTirage) {
    }

    protected SanteConnecteurJpa() {
    }

    public SanteConnecteurJpa(ConnecteurJpa.Cle cle, Etat etat) {
        this.locataireId = cle.locataireId();
        this.fournisseurId = cle.fournisseurId();
        noter(etat);
    }

    public final void noter(Etat etat) {
        this.dernierSucces = etat.dernierSucces();
        this.dernierEchec = etat.dernierEchec();
        this.dernierCode = etat.dernierCode();
        this.echecsConsecutifs = etat.echecsConsecutifs();
        this.ouvertJusqua = etat.ouvertJusqua();
        this.prochainTirage = etat.prochainTirage();
    }

    public UUID fournisseurId() {
        return fournisseurId;
    }

    public Etat etat() {
        return new Etat(dernierSucces, dernierEchec, dernierCode, echecsConsecutifs, ouvertJusqua, prochainTirage);
    }
}
