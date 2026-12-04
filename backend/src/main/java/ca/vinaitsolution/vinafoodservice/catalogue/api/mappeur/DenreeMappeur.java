package ca.vinaitsolution.vinafoodservice.catalogue.api.mappeur;

import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.AllergeneDenreeReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ArticleReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ConversionReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.DenreeReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.DenreeResumeReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.FournisseurReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.NutrimentReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.PortionReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ReferenceReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ReferencesReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.api.dto.ValeursNutritivesReponse;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.AllergeneDenreeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeDetailVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeResumeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutrimentVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ReferencesVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ValeursNutritivesVue;
import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

import java.util.List;

/** Vues du catalogue vers les réponses de l'API ; une valeur absente devient {@code null} dans le JSON. */
public final class DenreeMappeur {

    private DenreeMappeur() {
    }

    public static ReferencesReponse references(ReferencesVue vue) {
        return new ReferencesReponse(references(vue.categories()), references(vue.unites()), references(vue.allergenes()),
                vue.fournisseurs().stream().map(f -> new FournisseurReponse(f.id(), f.code(), f.nom())).toList());
    }

    public static PageReponse<DenreeResumeReponse> denrees(Page<DenreeResumeVue> page) {
        return new PageReponse<>(page.elements().stream().map(DenreeMappeur::resume).toList(), page.page(), page.taille(), page.total(),
                page.totalPages());
    }

    public static DenreeReponse denree(DenreeDetailVue vue) {
        DenreeResumeVue resume = vue.resume();
        return new DenreeReponse(resume.id(), resume.code(), resume.nom(), resume.categorieId(), resume.unitePrincipaleId(),
                resume.estActive(), vue.version(), allergenes(resume.allergenes()),
                vue.valeursNutritives().map(DenreeMappeur::valeurs).orElse(null),
                vue.conversions().stream().map(c -> new ConversionReponse(c.uniteId(), c.facteur())).toList(),
                vue.articles().stream().map(DenreeMappeur::article).toList());
    }

    private static List<ReferenceReponse> references(List<ReferenceVue> valeurs) {
        return valeurs.stream().map(v -> new ReferenceReponse(v.id(), v.code(), v.libelles(), v.estEnVigueur())).toList();
    }

    private static DenreeResumeReponse resume(DenreeResumeVue vue) {
        return new DenreeResumeReponse(vue.id(), vue.code(), vue.nom(), vue.categorieId(), vue.unitePrincipaleId(),
                vue.nombreFournisseurs(), allergenes(vue.allergenes()), vue.estActive());
    }

    private static List<AllergeneDenreeReponse> allergenes(List<AllergeneDenreeVue> allergenes) {
        return allergenes.stream().map(a -> new AllergeneDenreeReponse(a.allergeneId(), a.presence())).toList();
    }

    private static ValeursNutritivesReponse valeurs(ValeursNutritivesVue vue) {
        return new ValeursNutritivesReponse(vue.base(), vue.portion().map(p -> new PortionReponse(p.valeur(), p.uniteId())).orElse(null),
                vue.source().orElse(null), vue.reference().orElse(null), vue.nutriments().stream().map(DenreeMappeur::nutriment).toList());
    }

    private static NutrimentReponse nutriment(NutrimentVue vue) {
        return new NutrimentReponse(vue.nutriment(), vue.quantite(), vue.unite(), vue.pourcentageValeurQuotidienne().orElse(null));
    }

    private static ArticleReponse article(ArticleVue vue) {
        return new ArticleReponse(vue.id(), vue.fournisseurId(), vue.codeProduit(), vue.format(), vue.uniteCommandeId(), vue.facteur(),
                vue.estActif());
    }
}
