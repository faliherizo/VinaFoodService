package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.IntervalleCout;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Coût de revient d'une recette au site et à la date (EF-08, EF-10, EF-12) : la recette, son coût, son coût par portion, s'il est
 * partiel, son intervalle, et ses lignes expliquées.
 */
public record CoutRecetteVue(Recette recette, Montants montants, Optional<IntervalleCout> intervalle, List<LigneCoutVue> lignes) {

    /** Recette, type de plat, numéro de la version active chiffrée et portions de base. */
    public record Recette(UUID id, String nom, UUID typePlatId, int version, int portionsBase) {
    }

    /**
     * Coût de la recette et par portion, au cent, dans la devise de tenue du tenant (code ISO 4217, VF-88) ; partiel : minimum, au
     * moins une ligne n'est pas chiffrée.
     */
    public record Montants(BigDecimal cout, BigDecimal coutParPortion, boolean estPartiel, String devise) {
    }

    public CoutRecetteVue {
        lignes = List.copyOf(lignes);
    }
}
