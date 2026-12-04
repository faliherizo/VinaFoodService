package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.UUID;

/** Entité JPA de {@code tarification.site_contrat} : un site desservi par un contrat ; en ajout seul. */
@Entity
@Table(schema = "tarification", name = "site_contrat")
@IdClass(SiteContratJpa.Cle.class)
public class SiteContratJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "contrat_id")
    private UUID contratId;

    @Id
    @Column(name = "site_id")
    private UUID siteId;

    /** Clé composée : tenant, contrat et site. */
    public record Cle(UUID locataireId, UUID contratId, UUID siteId) implements Serializable {
    }

    protected SiteContratJpa() {
    }

    public SiteContratJpa(Cle cle) {
        this.locataireId = cle.locataireId();
        this.contratId = cle.contratId();
        this.siteId = cle.siteId();
    }

    public UUID contratId() {
        return contratId;
    }

    public UUID siteId() {
        return siteId;
    }
}
