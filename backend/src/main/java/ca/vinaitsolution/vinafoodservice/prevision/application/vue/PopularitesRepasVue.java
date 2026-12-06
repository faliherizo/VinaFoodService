package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Popularité d'un repas d'un site, telle que l'écran la présente (VF-17) : stratégie et version des paramètres, types de plat
 * désignés, configurations observées (la plus fréquente d'abord) et la popularité de celle demandée ou de la plus fréquente.
 */
public record PopularitesRepasVue(String strategie, long version, Optional<List<TypePrevisionVue>> typesPlat,
                                  List<ConfigurationObservee> configurations, Optional<PopulariteVue> popularite) {

    /** Types de plat offerts ensemble et nombre de services observés ainsi. */
    public record ConfigurationObservee(List<UUID> typesPlat, int observations) {

        public ConfigurationObservee {
            typesPlat = List.copyOf(typesPlat);
        }
    }

    public PopularitesRepasVue {
        configurations = List.copyOf(configurations);
    }
}
