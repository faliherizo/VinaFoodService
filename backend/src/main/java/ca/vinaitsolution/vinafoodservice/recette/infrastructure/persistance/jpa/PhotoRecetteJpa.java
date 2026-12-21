package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Ligne de {@code recette.photo} : métadonnées d'une photographie ; les écritures passent par le dépôt, conditionnelles. */
@Entity
@Table(schema = "recette", name = "photo")
@IdClass(PhotoRecetteJpa.Cle.class)
public class PhotoRecetteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    @Column(name = "id")
    private UUID id;

    @Column(name = "recette_id", nullable = false)
    private UUID recetteId;

    @Column(nullable = false)
    private int rang;

    @Column(name = "texte_remplacement", nullable = false)
    private String texteRemplacement;

    @Column(name = "type_media", nullable = false)
    private String typeMedia;

    @Column(nullable = false)
    private int largeur;

    @Column(nullable = false)
    private int hauteur;

    @Column(nullable = false)
    private int octets;

    @Column(nullable = false)
    private long version;

    @Column(name = "ajoutee_par", nullable = false, updatable = false)
    private String ajouteePar;

    @Column(name = "ajoutee_le", nullable = false, updatable = false)
    private Instant ajouteeLe;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Rang dans l'album de la recette et texte de remplacement. */
    public record Legende(UUID recetteId, int rang, String texteRemplacement) {
    }

    /** Image réencodée : type de média, dimensions en pixels, taille en octets. */
    public record Image(String typeMedia, int largeur, int hauteur, int octets) {
    }

    /** Version, auteur et instant de la dernière écriture. */
    public record Revision(long version, String par, Instant le) {
    }

    protected PhotoRecetteJpa() {
    }

    public PhotoRecetteJpa(Cle cle, Legende legende, Image image, Revision revision) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        this.recetteId = legende.recetteId();
        this.rang = legende.rang();
        this.texteRemplacement = legende.texteRemplacement();
        this.typeMedia = image.typeMedia();
        this.largeur = image.largeur();
        this.hauteur = image.hauteur();
        this.octets = image.octets();
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID id() {
        return id;
    }

    public UUID recetteId() {
        return recetteId;
    }

    public int rang() {
        return rang;
    }

    public String texteRemplacement() {
        return texteRemplacement;
    }

    public String typeMedia() {
        return typeMedia;
    }

    public int largeur() {
        return largeur;
    }

    public int hauteur() {
        return hauteur;
    }

    public int octets() {
        return octets;
    }

    public long version() {
        return version;
    }

    public String modifiePar() {
        return modifiePar;
    }

    public Instant modifieLe() {
        return modifieLe;
    }
}
