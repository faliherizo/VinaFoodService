package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/** Ligne de {@code recette.photo} : métadonnées d'une photographie, lue seulement (les écritures sont natives). */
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

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    protected PhotoRecetteJpa() {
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
