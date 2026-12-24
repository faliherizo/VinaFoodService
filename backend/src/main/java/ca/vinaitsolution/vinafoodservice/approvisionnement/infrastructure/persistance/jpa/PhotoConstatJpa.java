package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.jpa;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code approvisionnement.photo_constat} (VF-91, ADR 0203), en ajout seul : métadonnées d'une photo de non-conformité ;
 * le binaire est au stockage, sous une clé faite des seuls identifiants.
 */
@Entity
@Table(schema = "approvisionnement", name = "photo_constat")
@IdClass(PhotoConstatJpa.Cle.class)
public class PhotoConstatJpa {

    @Id
    private UUID locataireId;

    @Id
    private UUID id;

    private UUID receptionId;

    private UUID denreeId;

    private String typeMedia;

    private int taille;

    private String empreinte;

    private String deposeePar;

    private Instant deposeeLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Réception et article photographiés. */
    public record Article(UUID receptionId, UUID denreeId) {
    }

    /** Type de média, taille en octets et empreinte SHA-256 du binaire. */
    public record Fichier(String typeMedia, int taille, String empreinte) {
    }

    /** Auteur et instant du dépôt. */
    public record Depot(String par, Instant le) {
    }

    protected PhotoConstatJpa() {
    }

    public PhotoConstatJpa(Cle cle, Article article, Fichier fichier, Depot depot) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.receptionId = article.receptionId();
        this.denreeId = article.denreeId();
        this.typeMedia = fichier.typeMedia();
        this.taille = fichier.taille();
        this.empreinte = fichier.empreinte();
        this.deposeePar = depot.par();
        this.deposeeLe = depot.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public Article article() {
        return new Article(receptionId, denreeId);
    }

    public Fichier fichier() {
        return new Fichier(typeMedia, taille, empreinte);
    }

    public Depot depot() {
        return new Depot(deposeePar, deposeeLe);
    }
}
