package ca.vinaitsolution.vinafoodservice.prevision.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.util.UUID;

/** Entité JPA de {@code prevision.facteur} (ADR 0009) : un facteur ne se modifie pas, il se retire. */
@Entity
@Table(schema = "prevision", name = "facteur")
public class FacteurJpa {

    @Id
    private UUID id;

    @Column(name = "locataire_id", nullable = false, updatable = false)
    private UUID locataireId;

    @Column(name = "site_id", nullable = false, updatable = false)
    private UUID siteId;

    @Column(name = "nature", nullable = false, updatable = false)
    private String nature;

    @Column(name = "type_id", nullable = false, updatable = false)
    private UUID typeId;

    @Column(name = "du", nullable = false, updatable = false)
    private LocalDate du;

    @Column(name = "au", nullable = false, updatable = false)
    private LocalDate au;

    @Column(name = "effet_pourcentage", nullable = false, updatable = false)
    private int effetPourcentage;

    @Column(name = "description", nullable = false, updatable = false)
    private String description;

    protected FacteurJpa() {
    }

    /** Identifiants, site, nature et type. */
    public record Cle(UUID id, UUID locataireId, UUID siteId, String nature, UUID typeId) {
    }

    /** Période, effet et description. */
    public record Contenu(LocalDate du, LocalDate au, int effetPourcentage, String description) {
    }

    public FacteurJpa(Cle cle, Contenu contenu) {
        this.id = cle.id();
        this.locataireId = cle.locataireId();
        this.siteId = cle.siteId();
        this.nature = cle.nature();
        this.typeId = cle.typeId();
        this.du = contenu.du();
        this.au = contenu.au();
        this.effetPourcentage = contenu.effetPourcentage();
        this.description = contenu.description();
    }

    public Cle cle() {
        return new Cle(id, locataireId, siteId, nature, typeId);
    }

    public Contenu contenu() {
        return new Contenu(du, au, effetPourcentage, description);
    }
}
