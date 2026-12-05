package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * Entité JPA de {@code recette.parametres_nutrition} (ADR 0009) : une ligne par tenant, écrite par insertion puis par mise à jour
 * conditionnelle sur la version lue (ADR 0040) ; lue seulement par JPA.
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

    protected ParametresNutritionJpa() {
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
