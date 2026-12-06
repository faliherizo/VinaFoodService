package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.tarification.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.OffresFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ArticlesConditionnes;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleConditionneVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.TarifsPublies;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Offres d'un fournisseur vues de l'approvisionnement : ses articles actifs pour ces denrées (catalogue), puis leurs prix en vigueur
 * au jour (tarification), en deux lectures. Un article sans prix n'est pas une offre.
 */
@Component
public class OffresFournisseurAdaptateur implements OffresFournisseur {

    private final ArticlesConditionnes articles;
    private final TarifsPublies tarifs;

    public OffresFournisseurAdaptateur(ArticlesConditionnes articles, TarifsPublies tarifs) {
        this.articles = articles;
        this.tarifs = tarifs;
    }

    @Override
    public Map<DenreeId, List<OffreFournisseur>> offres(LocataireId locataire, FournisseurId fournisseur, Set<DenreeId> denrees,
                                                       LocalDate jour) {
        if (denrees.isEmpty()) {
            return Map.of();
        }
        List<ArticleConditionneVue> trouves = articles.articlesDesDenrees(locataire, Set.of(fournisseur.valeur()),
                denrees.stream().map(DenreeId::valeur).collect(Collectors.toSet()));
        Map<UUID, BigDecimal> prix = tarifs.prixEnVigueur(locataire, trouves.stream().map(ArticleConditionneVue::id)
                .collect(Collectors.toSet()), jour);
        return trouves.stream().filter(article -> prix.containsKey(article.id())).map(article -> offre(article, prix.get(article.id())))
                .collect(Collectors.groupingBy(OffreFournisseur::denree));
    }

    private static OffreFournisseur offre(ArticleConditionneVue article, BigDecimal prix) {
        return new OffreFournisseur(new ArticleId(article.id()), new DenreeId(article.denreeId()),
                new Conditionnement(article.codeProduit(), article.format(), article.facteur()), prix);
    }
}
