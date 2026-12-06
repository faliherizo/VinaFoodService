package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.List;
import java.util.Objects;

/** Facteur publié par la popularité prévue d'un repas (ADR 0104) : source, critère retenu ou relâché, valeurs. */
public record FacteurPopulariteVue(String source, boolean retenu, List<String> valeurs) {

    public FacteurPopulariteVue {
        Objects.requireNonNull(source, "source");
        valeurs = List.copyOf(valeurs);
    }
}
