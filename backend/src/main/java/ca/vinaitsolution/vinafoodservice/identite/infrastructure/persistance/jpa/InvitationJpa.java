package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.InvitationRattachement;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code identite.invitation} : une au plus par compte (ADR 0036). */
@Entity
@Table(schema = "identite", name = "invitation")
public class InvitationJpa {

    @Id
    private String empreinte;
    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;
    @Column(name = "utilisateur_id", nullable = false, updatable = false)
    private UUID utilisateurId;
    @Column(name = "expire_le", nullable = false, updatable = false)
    private Instant expireLe;

    protected InvitationJpa() {
    }

    public InvitationJpa(InvitationRattachement invitation) {
        this.empreinte = invitation.empreinte();
        this.locataireId = invitation.locataire().valeur();
        this.utilisateurId = invitation.utilisateur().valeur();
        this.expireLe = invitation.expireLe();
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

    public Instant expireLe() {
        return expireLe;
    }
}
