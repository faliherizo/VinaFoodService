package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/** Entité JPA de {@code organisation.parametre_organisation} (ADR 0009) : une ligne par tenant, lue par JPA, écrite par « insérer ou remplacer ». */
@Entity
@Table(schema = "organisation", name = "parametre_organisation")
public class ParametresOrganisationJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "catalogue_types_installation_id")
    private UUID catalogueTypesSiteId;

    @Column(name = "catalogue_types_lieu_id")
    private UUID catalogueTypesLieuId;

    @Column(name = "modifie_le", insertable = false)
    private Instant modifieLe;

    protected ParametresOrganisationJpa() {
    }

    public UUID catalogueTypesSiteId() {
        return catalogueTypesSiteId;
    }

    public UUID catalogueTypesLieuId() {
        return catalogueTypesLieuId;
    }
}
