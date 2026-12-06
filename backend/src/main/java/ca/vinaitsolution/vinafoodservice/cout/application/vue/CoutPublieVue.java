package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Coût publié d'une recette au site et à la date (VF-08) : type de plat, coût par portion au cent (un minimum si partiel) et
 * intervalle ({@code MOINS_CHER}, {@code NEUTRE}, {@code PLUS_CHER}) ; aucun intervalle pour un coût partiel ou un type sans bornes.
 */
public record CoutPublieVue(UUID recetteId, UUID typePlatId, BigDecimal coutParPortion, boolean estPartiel, Optional<String> intervalle) {

    public CoutPublieVue {
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(coutParPortion, "coutParPortion");
        Objects.requireNonNull(intervalle, "intervalle");
    }
}
