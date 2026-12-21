package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Attribution;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Entité JPA de {@code identite.attribution} ; {@code installationId} nul = tout le tenant (ADR 0009). */
@Entity
@Table(schema = "identite", name = "attribution")
public class AttributionJpa {

    private static final String MANUELLE = "manuelle";

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "utilisateur_id", nullable = false, updatable = false)
    private UUID utilisateurId;

    @Column(name = "role_id", nullable = false, updatable = false)
    private UUID roleId;

    @Column(name = "installation_id", updatable = false)
    private UUID installationId;

    /** Qui pose l'attribution : une personne, l'annuaire (EF-31) ou la fédération (ADR 0111). */
    @Column(name = "source", nullable = false, updatable = false)
    private String source;

    protected AttributionJpa() {
    }

    /** Entité à persister pour cette attribution du domaine. */
    public AttributionJpa(Attribution attribution) {
        this.id = attribution.id().valeur();
        this.locataireId = attribution.locataire().valeur();
        this.utilisateurId = attribution.cible().utilisateur().valeur();
        this.roleId = attribution.cible().role().valeur();
        this.installationId = attribution.portee().installation().orElse(null);
        this.source = MANUELLE;
    }

    public UUID id() {
        return id;
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID utilisateurId() {
        return utilisateurId;
    }

    public UUID roleId() {
        return roleId;
    }

    public UUID installationId() {
        return installationId;
    }
}
