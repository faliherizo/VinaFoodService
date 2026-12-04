package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code recette.recette} (ADR 0009), identifiée par sa clé complète {@code (locataire_id, id)}. Ses versions sont
 * des entités distinctes ({@link VersionRecetteJpa}), sans association : l'adaptateur les lit et les écrit explicitement.
 */
@Entity
@Table(schema = "recette", name = "recette")
@IdClass(RecetteJpa.Cle.class)
public class RecetteJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Id
    private UUID id;

    @Column(nullable = false)
    private String nom;

    @Column(name = "nom_normalise", nullable = false)
    private String nomNormalise;

    @Column(name = "type_plat_id", nullable = false)
    private UUID typePlatId;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par")
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Clé composée. */
    public record Cle(UUID locataireId, UUID id) implements Serializable {
    }

    /** Mets (affiché et normalisé) et type de plat. */
    public record Fiche(String nom, String nomNormalise, UUID typePlatId) {
    }

    /** Version d'agrégat, son auteur (sujet) et son instant (ADR 0040). */
    public record Suivi(long version, String modifiePar, Instant modifieLe) {
    }

    protected RecetteJpa() {
    }

    public RecetteJpa(Cle cle, Fiche fiche, Suivi suivi) {
        this.locataireId = cle.locataireId();
        this.id = cle.id();
        actualiser(fiche, suivi);
    }

    /** Recopie la fiche et le suivi d'un état plus récent. */
    public final void actualiser(Fiche fiche, Suivi suivi) {
        this.nom = fiche.nom();
        this.nomNormalise = fiche.nomNormalise();
        this.typePlatId = fiche.typePlatId();
        this.version = suivi.version();
        this.modifiePar = suivi.modifiePar();
        this.modifieLe = suivi.modifieLe();
    }

    public Cle cle() {
        return new Cle(locataireId, id);
    }

    public Fiche fiche() {
        return new Fiche(nom, nomNormalise, typePlatId);
    }

    public Suivi suivi() {
        return new Suivi(version, modifiePar, modifieLe);
    }
}
