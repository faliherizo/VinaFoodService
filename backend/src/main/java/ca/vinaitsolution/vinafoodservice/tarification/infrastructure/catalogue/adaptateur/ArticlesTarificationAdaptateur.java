package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.catalogue.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireArticles;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleRepertorieVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ArticlesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Couche anticorruption vers le port publié du catalogue (VF-02) : les articles actifs du fournisseur, d'une denrée active, désignés
 * par leur code produit ; aucun type du catalogue ne traverse la frontière.
 */
@Component
public class ArticlesTarificationAdaptateur implements ArticlesTarification {

    private final RepertoireArticles articles;

    public ArticlesTarificationAdaptateur(RepertoireArticles articles) {
        this.articles = articles;
    }

    @Override
    public Map<String, ArticleRetenu> actifsParCode(LocataireId locataire, FournisseurId fournisseur, Set<String> codes) {
        return articles.articlesActifs(locataire, fournisseur.valeur().toString(), codes).stream()
                .map(ArticlesTarificationAdaptateur::retenu)
                .collect(Collectors.toMap(ArticleRetenu::codeProduit, Function.identity(), (premier, second) -> premier));
    }

    static ArticleRetenu retenu(ArticleRepertorieVue article) {
        return new ArticleRetenu(new ArticleId(article.id()), new DenreeId(article.denreeId()), article.codeProduit(),
                article.designation(), article.format());
    }
}
