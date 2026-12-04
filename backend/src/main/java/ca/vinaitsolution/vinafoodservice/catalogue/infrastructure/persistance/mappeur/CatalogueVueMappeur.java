package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.AllergeneDenreeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ConversionVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeDetailVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeResumeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutrimentVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.PortionVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ValeursNutritivesVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.AllergeneDenreeJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.ArticleFournisseurJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.ConversionUniteJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.DenreeJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.NutrimentDenreeJpa;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.Optional;

/**
 * Entités JPA → vues du catalogue, dans un ordre stable : allergènes et conversions par identifiant, nutriments dans l'ordre de
 * l'étiquette, articles par code produit. Les décimaux sortent sans zéros de fin (18, et non 18.000000).
 */
public final class CatalogueVueMappeur {

    private CatalogueVueMappeur() {
    }

    public static DenreeResumeVue resume(DenreeJpa ligne) {
        DenreeJpa.Fiche fiche = ligne.fiche();
        int fournisseurs = (int) ligne.articles().stream().filter(ArticleFournisseurJpa::estActif)
                .map(ArticleFournisseurJpa::fournisseurId).distinct().count();
        return new DenreeResumeVue(ligne.id(), fiche.code(), fiche.nom(), fiche.categorieId(), ligne.unitePrincipaleId(), fournisseurs,
                ligne.allergenes().stream().sorted(Comparator.comparing(AllergeneDenreeJpa::allergeneId))
                        .map(allergene -> new AllergeneDenreeVue(allergene.allergeneId(), allergene.presence())).toList(),
                fiche.estActive());
    }

    public static DenreeDetailVue detail(DenreeJpa ligne) {
        return new DenreeDetailVue(resume(ligne), ligne.suivi().version(), valeurs(ligne),
                ligne.conversions().stream().sorted(Comparator.comparing(ConversionUniteJpa::uniteId))
                        .map(conversion -> new ConversionVue(conversion.uniteId(), simplifie(conversion.facteur()))).toList(),
                ligne.articles().stream().sorted(Comparator.comparing(ArticleFournisseurJpa::codeProduit)
                        .thenComparing(ArticleFournisseurJpa::id)).map(CatalogueVueMappeur::article).toList());
    }

    private static Optional<ValeursNutritivesVue> valeurs(DenreeJpa ligne) {
        DenreeJpa.Nutrition nutrition = ligne.nutrition();
        return Optional.ofNullable(nutrition.base()).map(base -> new ValeursNutritivesVue(base,
                Optional.ofNullable(nutrition.portionValeur())
                        .map(valeur -> new PortionVue(simplifie(valeur), nutrition.portionUniteId())),
                Optional.ofNullable(nutrition.source()), Optional.empty(),
                ligne.nutriments().stream().sorted(Comparator.comparing(nutriment -> Nutriment.valueOf(nutriment.nutriment())))
                        .map(CatalogueVueMappeur::nutriment).toList()));
    }

    private static NutrimentVue nutriment(NutrimentDenreeJpa ligne) {
        return new NutrimentVue(ligne.nutriment(), simplifie(ligne.quantite()),
                Nutriment.valueOf(ligne.nutriment()).unite().name(), Optional.empty());
    }

    /** Sans zéros de fin et jamais en notation scientifique : 18.000000 → 18, 0.001000 → 0.001. */
    static BigDecimal simplifie(BigDecimal valeur) {
        BigDecimal reduite = valeur.stripTrailingZeros();
        return reduite.scale() < 0 ? reduite.setScale(0) : reduite;
    }

    private static ArticleVue article(ArticleFournisseurJpa ligne) {
        return new ArticleVue(ligne.id(), ligne.fournisseurId(), ligne.codeProduit(), ligne.format(), ligne.uniteCommandeId(),
                simplifie(ligne.facteur()), ligne.estActif());
    }
}
