package ca.vinaitsolution.vinafoodservice.cout.infrastructure.tarification.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ArticlesConditionnes;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleConditionneVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.OffresSite;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.TarifsPublies;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Offres des denrées au site, vues du coût : les articles actifs des fournisseurs du site pour ces denrées (catalogue), puis leurs prix
 * en vigueur au jour (tarification), en deux lectures. Un article sans prix n'est pas une offre.
 */
@Component
public class OffresSiteAdaptateur implements OffresSite {

    private final ArticlesConditionnes articles;
    private final TarifsPublies tarifs;

    public OffresSiteAdaptateur(ArticlesConditionnes articles, TarifsPublies tarifs) {
        this.articles = articles;
        this.tarifs = tarifs;
    }

    @Override
    public Map<DenreeId, List<Offre>> offres(LocataireId locataire, Criteres criteres) {
        List<ArticleConditionneVue> trouves = articles.articlesDesDenrees(locataire,
                criteres.fournisseurs().stream().map(FournisseurId::valeur).collect(Collectors.toSet()),
                criteres.denrees().stream().map(DenreeId::valeur).collect(Collectors.toSet()));
        Set<UUID> identifiants = trouves.stream().map(ArticleConditionneVue::id).collect(Collectors.toSet());
        Map<UUID, BigDecimal> prix = tarifs.prixEnVigueur(locataire, identifiants, criteres.jour());
        return trouves.stream().filter(article -> prix.containsKey(article.id()))
                .map(article -> offre(article, prix.get(article.id())))
                .collect(Collectors.groupingBy(OffreDeDenree::denree, Collectors.mapping(OffreDeDenree::offre, Collectors.toList())));
    }

    private static OffreDeDenree offre(ArticleConditionneVue article, BigDecimal prix) {
        return new OffreDeDenree(new DenreeId(article.denreeId()), new Offre(new ArticleId(article.id()),
                new FournisseurId(article.fournisseurId()),
                new Offre.Conditionnement(article.codeProduit(), article.format(), article.facteur()), prix));
    }

    /** Offre et denrée qu'elle chiffre. */
    private record OffreDeDenree(DenreeId denree, Offre offre) {
    }
}
