package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.util.List;

/**
 * Popularité relative d'un repas d'un site (VF-17, EF-23) : stratégie et version des paramètres, types de plat désignés,
 * configurations observées (la plus fréquente d'abord) et la popularité de celle demandée ou de la plus fréquente (nulle si aucune
 * n'est observée).
 */
public record PopularitesRepasReponse(String strategie, long version, boolean typesPlatDesignes, List<TypePlatPopulariteReponse> typesPlat,
                                      List<ChoixObservesReponse> configurations, PopulariteReponse popularite) {
}
