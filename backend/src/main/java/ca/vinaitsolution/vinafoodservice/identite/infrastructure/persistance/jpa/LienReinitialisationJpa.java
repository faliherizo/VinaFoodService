package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code identite.lien_reinitialisation} : empreinte du jeton seule, un lien au plus par compte (ADR 0039). */
@Entity
@Table(schema = "identite", name = "lien_reinitialisation")
public class LienReinitialisationJpa {

    /** Un lien au plus par compte : la personne identifie la ligne, l'empreinte change à chaque nouveau lien. */
    @Id
    @Column(name = "utilisateur_id")
    private UUID utilisateurId;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;
    @Column(name = "empreinte", nullable = false)
    private String empreinte;
    @Column(name = "emis_le", nullable = false)
    private Instant emisLe;
    @Column(name = "expire_le", nullable = false)
    private Instant expireLe;

    protected LienReinitialisationJpa() {
    }


    public String empreinte() {
        return empreinte;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID utilisateurId() {
        return utilisateurId;
    }

    public Instant emisLe() {
        return emisLe;
    }

    public Instant expireLe() {
        return expireLe;
    }
}
