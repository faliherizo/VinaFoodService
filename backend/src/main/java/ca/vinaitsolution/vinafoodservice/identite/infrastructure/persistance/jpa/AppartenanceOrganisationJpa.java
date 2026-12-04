package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.util.UUID;

/** Entité JPA de {@code identite.appartenance_organisation} (VF-01c) ; écrite par requêtes natives seulement. */
@Entity
@Table(schema = "identite", name = "appartenance_organisation")
public class AppartenanceOrganisationJpa {

    @Id
    @Column(name = "utilisateur_id", nullable = false)
    private UUID utilisateurId;
    @Column(name = "locataire_id", nullable = false)
    private UUID locataireId;
    @Column(name = "partenaire_id", nullable = false)
    private UUID partenaireId;

    protected AppartenanceOrganisationJpa() {
    }

    public UUID partenaireId() {
        return partenaireId;
    }
}
