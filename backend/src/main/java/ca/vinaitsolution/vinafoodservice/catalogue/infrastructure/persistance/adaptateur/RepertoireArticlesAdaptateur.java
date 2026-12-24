package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ArticlesConditionnes;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireArticles;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleConditionneVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleRepertorieVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.DecoupageParLots;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Articles actifs d'un fournisseur par code produit, en une requête JPQL paramétrée (au plus 5 000 codes, ceux d'une liste de prix) ;
 * servie par l'index unique partiel {@code article_fournisseur_code_uk}. Articles actifs des denrées d'une page de recettes chez les
 * fournisseurs d'un site (VF-06), servis par {@code article_fournisseur_denree_ix} ; une denrée retirée garde ses articles actifs. Ces
 * derniers sont lus par lots de {@value DecoupageParLots#TAILLE} denrées et de {@value DecoupageParLots#TAILLE} fournisseurs (VF-87).
 */
@Component
public class RepertoireArticlesAdaptateur implements RepertoireArticles, ArticlesConditionnes {

    private static final String ACTIFS = """
            select new ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleRepertorieVue(ar.id, d.id, ar.codeProduit,
                   ar.format, d.nom)
            from DenreeJpa d join d.articles ar
            where d.locataireId = :locataire and d.estActive = true and ar.estActif = true and ar.fournisseurId = :fournisseur
              and ar.codeProduit in :codes
            order by ar.codeProduit
            """;
    private static final String DES_DENREES = """
            select new ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleConditionneVue(ar.id, d.id, ar.fournisseurId,
                   ar.codeProduit, ar.format, ar.facteur)
            from DenreeJpa d join d.articles ar
            where d.locataireId = :locataire and ar.estActif = true and ar.fournisseurId in :fournisseurs and d.id in :denrees
            order by d.id, ar.fournisseurId, ar.codeProduit
            """;

    /**
     * Ordre du contrat, appliqué en Java quel que soit le nombre de lots et le SGBD : denrée puis fournisseur selon
     * {@link DecoupageParLots#ORDRE_UUID}. Le tri est stable et ne compare pas le code produit : une paire (denrée, fournisseur) vient
     * d'une seule requête, où la base a rangé les codes selon sa collation.
     */
    private static final Comparator<ArticleConditionneVue> DENREE_PUIS_FOURNISSEUR = Comparator
            .comparing(ArticleConditionneVue::denreeId, DecoupageParLots.ORDRE_UUID)
            .thenComparing(ArticleConditionneVue::fournisseurId, DecoupageParLots.ORDRE_UUID);

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public RepertoireArticlesAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArticleRepertorieVue> articlesActifs(LocataireId locataire, String fournisseurId, Set<String> codesProduit) {
        if (codesProduit.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        return entites.createQuery(ACTIFS, ArticleRepertorieVue.class).setParameter("locataire", locataire.valeur())
                .setParameter("fournisseur", UUID.fromString(fournisseurId)).setParameter("codes", codesProduit).getResultList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArticleConditionneVue> articlesDesDenrees(LocataireId locataire, Set<UUID> fournisseurs, Set<UUID> denrees) {
        if (fournisseurs.isEmpty() || denrees.isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        List<List<UUID>> lotsFournisseurs = DecoupageParLots.lots(fournisseurs);
        List<ArticleConditionneVue> articles = new ArrayList<>();
        for (List<UUID> lotDenrees : DecoupageParLots.lots(denrees)) {
            for (List<UUID> lotFournisseurs : lotsFournisseurs) {
                articles.addAll(entites.createQuery(DES_DENREES, ArticleConditionneVue.class).setParameter("locataire", locataire.valeur())
                        .setParameter("fournisseurs", lotFournisseurs).setParameter("denrees", lotDenrees).getResultList());
            }
        }
        articles.sort(DENREE_PUIS_FOURNISSEUR);
        return List.copyOf(articles);
    }
}
