package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.io.Serializable;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Entité JPA de {@code inventaire.lot} (ADR 0132, 0189), en ajout seul : {@code @Immutable}, écrite par {@code persist} et relue par sa
 * clé ; la quantité restante n'y figure pas, elle est la somme des imputations. Conversion : {@code InventairePersistanceMappeur}.
 */
@Entity
@Immutable
@Table(schema = "inventaire", name = "lot")
@IdClass(LotJpa.Cle.class)
public class LotJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID siteId;

    private UUID denreeId;

    private UUID uniteId;

    private String numero;

    private LocalDate peremption;

    private UUID lieuId;

    private LocalDate congeleLe;

    private UUID parentId;

    private String creePar;

    private Instant creeLe;

    /** Clé composée : tenant et identifiant. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Site, denrée et unité du lot. */
    public record Denree(UUID siteId, UUID denreeId, UUID uniteId) {
    }

    /** Numéro, péremption, lieu, jour de congélation et lot d'origine, chacun facultatif. */
    public record Caracteristiques(String numero, LocalDate peremption, UUID lieuId, LocalDate congeleLe, UUID parentId) {
    }

    /** Auteur et instant de la création. */
    public record Creation(String par, Instant le) {
    }

    protected LotJpa() {
    }

    public LotJpa(Cle cle, Denree denree, Caracteristiques caracteristiques, Creation creation) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.siteId = denree.siteId();
        this.denreeId = denree.denreeId();
        this.uniteId = denree.uniteId();
        this.numero = caracteristiques.numero();
        this.peremption = caracteristiques.peremption();
        this.lieuId = caracteristiques.lieuId();
        this.congeleLe = caracteristiques.congeleLe();
        this.parentId = caracteristiques.parentId();
        this.creePar = creation.par();
        this.creeLe = creation.le();
    }

    public Cle cle() {
        return new Cle(locataireId, id);
    }

    public Denree denree() {
        return new Denree(siteId, denreeId, uniteId);
    }

    public Caracteristiques caracteristiques() {
        return new Caracteristiques(numero, peremption, lieuId, congeleLe, parentId);
    }

    public Creation creation() {
        return new Creation(creePar, creeLe);
    }
}
