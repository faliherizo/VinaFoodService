package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code recette.parametres_nutrition} (ADR 0009) : une ligne par tenant, écrite par insertion puis par mise à jour
 * conditionnelle sur la version lue (ADR 0040).
 */
@Entity
@Table(schema = "recette", name = "parametres_nutrition")
public class ParametresNutritionJpa {

    @Id
    @Column(name = "locataire_id")
    private UUID locataireId;

    @Column(name = "unite_masse_id", nullable = false)
    private UUID uniteMasseId;

    @Column(nullable = false)
    private long version;

    @Column(name = "modifie_par", nullable = false)
    private String modifiePar;

    @Column(name = "modifie_le", nullable = false)
    private Instant modifieLe;

    /** Version, auteur et instant de la dernière écriture. */
    public record Revision(long version, String par, Instant le) {
    }

    protected ParametresNutritionJpa() {
    }

    public ParametresNutritionJpa(UUID locataireId, UUID uniteMasseId, Revision revision) {
        this.locataireId = locataireId;
        this.uniteMasseId = uniteMasseId;
        this.version = revision.version();
        this.modifiePar = revision.par();
        this.modifieLe = revision.le();
    }

    public Revision revision() {
        return new Revision(version, modifiePar, modifieLe);
    }

    public UUID locataireId() {
        return locataireId;
    }

    public UUID uniteMasseId() {
        return uniteMasseId;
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
