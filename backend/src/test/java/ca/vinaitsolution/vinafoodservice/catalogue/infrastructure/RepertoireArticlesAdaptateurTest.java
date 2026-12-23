package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ArticlesConditionnes;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireArticles;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleConditionneVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleRepertorieVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Port publié du catalogue (VF-03) : les articles actifs d'un fournisseur désignés par code ; le parcours complet est éprouvé par la
 * tarification. Aucun code demandé ⇒ aucune requête et aucune ligne.
 */
class RepertoireArticlesAdaptateurTest extends IntegrationPostgres {

    @Autowired
    private RepertoireArticles articles;

    @Autowired
    private ArticlesConditionnes conditionnes;

    @Test
    void doitNeRienRendreSansCodeDemande() {
        // Act
        List<ArticleRepertorieVue> trouves = articles.articlesActifs(new LocataireId(UUID.randomUUID()), UUID.randomUUID().toString(),
                Set.of());

        // Assert
        assertThat(trouves).isEmpty();
    }

    @Test
    void doitNeRienConditionnerSansFournisseur() {
        // Act
        List<ArticleConditionneVue> trouves = conditionnes.articlesDesDenrees(new LocataireId(UUID.randomUUID()), Set.of(),
                Set.of(UUID.randomUUID()));

        // Assert
        assertThat(trouves).isEmpty();
    }

    @Test
    void doitNeRienConditionnerSansDenree() {
        // Act
        List<ArticleConditionneVue> trouves = conditionnes.articlesDesDenrees(new LocataireId(UUID.randomUUID()), Set.of(UUID.randomUUID()),
                Set.of());

        // Assert
        assertThat(trouves).isEmpty();
    }
}
