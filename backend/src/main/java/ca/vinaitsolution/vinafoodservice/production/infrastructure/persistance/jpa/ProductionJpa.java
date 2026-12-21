package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code production.production} (ADR 0009), en lecture : l'écriture passe par
 * {@code ProductionDepot.enregistrer}, seule à corriger une saisie sans course entre deux premières saisies.
 */
@Entity
@Table(schema = "production", name = "production")
public class ProductionJpa {

    @Id
    private UUID id;

    private UUID locataireId;

    private UUID siteId;

    private LocalDate jour;

    private UUID typeRepasId;

    private UUID recetteId;

    private String nomMets;

    private BigDecimal planifiee;

    private BigDecimal produite;

    private BigDecimal servie;

    private String motifEcart;

    private String saisiePar;

    private Instant saisieLe;

    protected ProductionJpa() {
    }

    public ProductionJpa(Cle cle, Contenu contenu) {
        this.id = cle.id();
        this.locataireId = cle.locataireId();
        this.siteId = cle.siteId();
        this.jour = cle.jour();
        this.typeRepasId = cle.typeRepasId();
        this.recetteId = cle.recetteId();
        this.nomMets = cle.nomMets();
        this.planifiee = contenu.planifiee();
        this.produite = contenu.produite();
        this.servie = contenu.servie();
        this.motifEcart = contenu.motifEcart();
        this.saisiePar = contenu.saisiePar();
        this.saisieLe = contenu.saisieLe();
    }

    /** Identifiants, repas et mets : ce qui ne change jamais. */
    public record Cle(UUID id, UUID locataireId, UUID siteId, LocalDate jour, UUID typeRepasId, UUID recetteId, String nomMets) {
    }

    /** Ce que change chaque correction. */
    public record Contenu(BigDecimal planifiee, BigDecimal produite, BigDecimal servie, String motifEcart, String saisiePar,
                         Instant saisieLe) {
    }

    public Cle cle() {
        return new Cle(id, locataireId, siteId, jour, typeRepasId, recetteId, nomMets);
    }

    public Contenu contenu() {
        return new Contenu(planifiee, produite, servie, motifEcart, saisiePar, saisieLe);
    }
}
