package ca.vinaitsolution.vinafoodservice.production.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Entité JPA de {@code production.surplus} (ADR 0009) : un surplus s'ajoute, il ne se modifie pas. */
@Entity
@Table(schema = "production", name = "surplus")
public class SurplusJpa {

    @Id
    private UUID id;

    private UUID locataireId;

    private UUID siteId;

    private LocalDate jour;

    private UUID typeRepasId;

    private UUID recetteId;

    private String nomMets;

    private BigDecimal portions;

    private LocalDate utiliserAuPlusTard;

    private UUID lieuId;

    private String nomLieu;

    private UUID productionId;

    private String saisiePar;

    private Instant saisieLe;

    protected SurplusJpa() {
    }

    /** Identifiants et repas. */
    public record Cle(UUID id, UUID locataireId, UUID siteId, LocalDate jour, UUID typeRepasId) {
    }

    /** Mets, portions, conservation et production d'origine. */
    public record Contenu(UUID recetteId, String nomMets, BigDecimal portions, LocalDate utiliserAuPlusTard, UUID lieuId,
                          String nomLieu, UUID productionId) {
    }

    /** Qui a écrit, et quand. */
    public record Saisie(String par, Instant le) {
    }

    public SurplusJpa(Cle cle, Contenu contenu, Saisie saisie) {
        this.id = cle.id();
        this.locataireId = cle.locataireId();
        this.siteId = cle.siteId();
        this.jour = cle.jour();
        this.typeRepasId = cle.typeRepasId();
        this.recetteId = contenu.recetteId();
        this.nomMets = contenu.nomMets();
        this.portions = contenu.portions();
        this.utiliserAuPlusTard = contenu.utiliserAuPlusTard();
        this.lieuId = contenu.lieuId();
        this.nomLieu = contenu.nomLieu();
        this.productionId = contenu.productionId();
        this.saisiePar = saisie.par();
        this.saisieLe = saisie.le();
    }

    public Cle cle() {
        return new Cle(id, locataireId, siteId, jour, typeRepasId);
    }

    public Contenu contenu() {
        return new Contenu(recetteId, nomMets, portions, utiliserAuPlusTard, lieuId, nomLieu, productionId);
    }

    public Saisie saisie() {
        return new Saisie(saisiePar, saisieLe);
    }
}
