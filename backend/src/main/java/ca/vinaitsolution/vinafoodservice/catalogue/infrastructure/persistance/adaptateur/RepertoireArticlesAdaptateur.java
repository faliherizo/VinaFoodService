package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireArticles;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleRepertorieVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Articles actifs d'un fournisseur par code produit, en une requête JPQL paramétrée (au plus 5 000 codes, ceux d'une liste de prix) ;
 * servie par l'index unique partiel {@code article_fournisseur_code_uk}.
 */
@Component
public class RepertoireArticlesAdaptateur implements RepertoireArticles {

    private static final String ACTIFS = """
            select new ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleRepertorieVue(ar.id, d.id, ar.codeProduit,
                   ar.format, d.nom)
            from DenreeJpa d join d.articles ar
            where d.locataireId = :locataire and d.estActive = true and ar.estActif = true and ar.fournisseurId = :fournisseur
              and ar.codeProduit in :codes
            order by ar.codeProduit
            """;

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
}
