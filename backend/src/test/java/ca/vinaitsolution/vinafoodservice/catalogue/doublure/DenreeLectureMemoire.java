package ca.vinaitsolution.vinafoodservice.catalogue.doublure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.critere.CriteresDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.DenreeLecture;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.AllergeneDenreeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ConversionVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeDetailVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeResumeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.NutrimentVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.PortionVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ValeursNutritivesVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.ArticleFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.entite.Denree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.ValeursNutritives;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/** Doublure de lecture, sur les denrées de la doublure d'écriture ; mêmes garanties que l'adaptateur (suite de contrat). */
public final class DenreeLectureMemoire implements DenreeLecture {

    private final DenreeRepositoryMemoire denrees;

    public DenreeLectureMemoire(DenreeRepositoryMemoire denrees) {
        this.denrees = denrees;
    }

    @Override
    public Page<DenreeResumeVue> denrees(LocataireId locataire, CriteresDenrees criteres, Pagination pagination) {
        List<DenreeResumeVue> retenues = denrees.toutes().stream().filter(d -> d.locataire().equals(locataire)).filter(retenue(criteres))
                .sorted(Comparator.comparing((Denree d) -> d.contenu().fiche().nom().valeur().toLowerCase(Locale.ROOT))
                        .thenComparing(d -> d.contenu().fiche().code().valeur()).thenComparing(d -> d.id().valeur()))
                .map(DenreeLectureMemoire::resume).toList();
        return new Page<>(retenues.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenues.size());
    }

    @Override
    public Optional<DenreeDetailVue> denree(LocataireId locataire, DenreeId denree) {
        return denrees.charger(locataire, denree).map(DenreeLectureMemoire::detail);
    }

    private static Predicate<Denree> retenue(CriteresDenrees criteres) {
        Predicate<Denree> active = d -> criteres.inclureRetirees() || d.contenu().estActive();
        Predicate<Denree> categorie = d -> criteres.categorie().map(c -> c.equals(d.contenu().fiche().categorie().valeur())).orElse(true);
        Predicate<Denree> allergene = d -> criteres.allergene()
                .map(a -> d.contenu().fiche().allergenes().keySet().stream().anyMatch(id -> id.valeur().equals(a))).orElse(true);
        Predicate<Denree> texte = d -> criteres.recherche().map(r -> contient(d, r.toLowerCase(Locale.ROOT))).orElse(true);
        return active.and(categorie).and(allergene).and(texte);
    }

    private static boolean contient(Denree denree, String recherche) {
        Denree.Fiche fiche = denree.contenu().fiche();
        return fiche.nom().valeur().toLowerCase(Locale.ROOT).contains(recherche)
                || fiche.code().valeur().toLowerCase(Locale.ROOT).contains(recherche)
                || denree.contenu().articles().stream().anyMatch(a -> a.code().valeur().toLowerCase(Locale.ROOT).contains(recherche));
    }

    private static DenreeResumeVue resume(Denree denree) {
        Denree.Fiche fiche = denree.contenu().fiche();
        int fournisseurs = (int) denree.contenu().articles().stream().filter(ArticleFournisseur::estActif)
                .map(ArticleFournisseur::fournisseur).distinct().count();
        return new DenreeResumeVue(denree.id().valeur(), fiche.code().valeur(), fiche.nom().valeur(), fiche.categorie().valeur(),
                denree.identite().unitePrincipale().valeur(), fournisseurs, fiche.allergenes().entrySet().stream()
                .map(e -> new AllergeneDenreeVue(e.getKey().valeur(), e.getValue().name()))
                .sorted(Comparator.comparing(AllergeneDenreeVue::allergeneId)).toList(), denree.contenu().estActive());
    }

    private static DenreeDetailVue detail(Denree denree) {
        return new DenreeDetailVue(resume(denree), denree.revision().version().numero(),
                denree.contenu().valeursNutritives().map(DenreeLectureMemoire::valeurs),
                denree.contenu().conversions().entrySet().stream().map(e -> new ConversionVue(e.getKey().valeur(), e.getValue().valeur()))
                        .sorted(Comparator.comparing(ConversionVue::uniteId)).toList(),
                denree.contenu().articles().stream().map(DenreeLectureMemoire::article)
                        .sorted(Comparator.comparing(ArticleVue::codeProduit).thenComparing(ArticleVue::id)).toList());
    }

    private static ValeursNutritivesVue valeurs(ValeursNutritives valeurs) {
        return new ValeursNutritivesVue(valeurs.base().name(),
                valeurs.portion().map(p -> new PortionVue(p.valeur(), p.unite().valeur())), valeurs.source().map(s -> s.valeur()),
                Optional.empty(), valeurs.quantites().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> new NutrimentVue(e.getKey().name(), e.getValue(), e.getKey().unite().name(), Optional.empty())).toList());
    }

    private static ArticleVue article(ArticleFournisseur article) {
        UUID id = article.id().valeur();
        return new ArticleVue(id, article.fournisseur().valeur(), article.code().valeur(), article.conditionnement().format().valeur(),
                article.conditionnement().uniteCommande().valeur(), article.conditionnement().facteur().valeur(), article.estActif());
    }
}
