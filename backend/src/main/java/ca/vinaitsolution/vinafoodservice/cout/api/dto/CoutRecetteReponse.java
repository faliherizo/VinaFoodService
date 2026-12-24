package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Coût de revient d'une recette au site et à la date (EF-08, EF-10, EF-12), dans la devise de tenue du tenant (code ISO 4217, VF-88) :
 * partiel, le coût est un minimum et l'intervalle est {@code null} ; l'intervalle est aussi {@code null} pour un type de plat sans
 * bornes.
 */
public record CoutRecetteReponse(UUID recetteId, String nom, UUID typePlatId, int version, int portions, BigDecimal cout,
                                 BigDecimal coutParPortion, boolean estPartiel, String devise, String intervalle,
                                 List<LigneCoutReponse> lignes) {
}
