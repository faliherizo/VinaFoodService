package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.math.BigDecimal;
import java.util.UUID;

/** Colonnes de contenu de {@code recette.version_recette} : portionnement, cuisson et maintien de la qualité. */
@Embeddable
public class ContenuVersionJpa {

    @Column(name = "portions_base", nullable = false)
    private int portionsBase;

    @Column(name = "portion_valeur")
    private BigDecimal portionValeur;

    @Column(name = "portion_unite_id")
    private UUID portionUniteId;

    @Column(name = "perte_preparation", nullable = false)
    private BigDecimal pertePreparation;

    @Column(name = "perte_cuisson", nullable = false)
    private BigDecimal perteCuisson;

    @Column(name = "mode_cuisson_id")
    private UUID modeCuissonId;

    @Column(name = "temps_preparation")
    private Integer tempsPreparation;

    @Column(name = "temps_cuisson")
    private Integer tempsCuisson;

    @Column(name = "temperature_cuisson")
    private BigDecimal temperatureCuisson;

    @Column(name = "consigne_maintien")
    private String consigneMaintien;

    @Column(name = "temperature_maintien")
    private BigDecimal temperatureMaintien;

    @Column(name = "duree_maintien")
    private Integer dureeMaintien;

    /** Portions de base, portion servie (valeur et unité), pertes. */
    public record Portionnement(int portionsBase, BigDecimal portionValeur, UUID portionUniteId, Pertes pertes) {
    }

    /** Pertes à la préparation et à la cuisson. */
    public record Pertes(BigDecimal preparation, BigDecimal cuisson) {
    }

    /** Mode, temps de préparation et de cuisson, température. */
    public record Cuisson(UUID modeId, Integer tempsPreparation, Integer tempsCuisson, BigDecimal temperature) {
    }

    /** Consigne, température et durée maximale de maintien. */
    public record Maintien(String consigne, BigDecimal temperature, Integer dureeMaximale) {
    }

    protected ContenuVersionJpa() {
    }

    public ContenuVersionJpa(Portionnement portionnement, Cuisson cuisson, Maintien maintien) {
        this.portionsBase = portionnement.portionsBase();
        this.portionValeur = portionnement.portionValeur();
        this.portionUniteId = portionnement.portionUniteId();
        this.pertePreparation = portionnement.pertes().preparation();
        this.perteCuisson = portionnement.pertes().cuisson();
        this.modeCuissonId = cuisson.modeId();
        this.tempsPreparation = cuisson.tempsPreparation();
        this.tempsCuisson = cuisson.tempsCuisson();
        this.temperatureCuisson = cuisson.temperature();
        this.consigneMaintien = maintien.consigne();
        this.temperatureMaintien = maintien.temperature();
        this.dureeMaintien = maintien.dureeMaximale();
    }

    public Portionnement portionnement() {
        return new Portionnement(portionsBase, portionValeur, portionUniteId, new Pertes(pertePreparation, perteCuisson));
    }

    public Cuisson cuisson() {
        return new Cuisson(modeCuissonId, tempsPreparation, tempsCuisson, temperatureCuisson);
    }

    public Maintien maintien() {
        return new Maintien(consigneMaintien, temperatureMaintien, dureeMaintien);
    }
}
