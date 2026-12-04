package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.util.List;
import java.util.Optional;

/** Fiche d'une denrée et sa version courante (ADR 0040), à renvoyer à chaque modification. */
public record DenreeDetailVue(DenreeResumeVue resume, long version, Optional<ValeursNutritivesVue> valeursNutritives,
                              List<ConversionVue> conversions, List<ArticleVue> articles) {

    public DenreeDetailVue {
        conversions = List.copyOf(conversions);
        articles = List.copyOf(articles);
    }

    public DenreeDetailVue avecValeurs(ValeursNutritivesVue enrichies) {
        return new DenreeDetailVue(resume, version, Optional.of(enrichies), conversions, articles);
    }
}
