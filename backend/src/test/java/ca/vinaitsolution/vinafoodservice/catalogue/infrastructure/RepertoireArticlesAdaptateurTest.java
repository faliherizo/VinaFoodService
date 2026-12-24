package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.port.ArticlesConditionnes;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.RepertoireArticles;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleConditionneVue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleRepertorieVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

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

    /**
     * VF-87 : 1 200 denrées et 1 102 fournisseurs demandés (trois réels, dont deux dans le second lot de fournisseurs), soit quatre
     * requêtes ; même liste, dans le même ordre (denrée, fournisseur, code), que la lecture SQL en une fois.
     */
    @Test
    void doitLireParLotsLaMemeListeDansLeMemeOrdreQuEnUneFois() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        List<UUID> reels = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        Set<UUID> denrees = inscrire(locataire, 1_200, reels);
        Set<UUID> fournisseurs = new LinkedHashSet<>();
        fournisseurs.add(reels.get(0));
        IntStream.range(0, 999).forEach(rang -> fournisseurs.add(UUID.randomUUID()));
        fournisseurs.add(reels.get(1));
        IntStream.range(0, 100).forEach(rang -> fournisseurs.add(UUID.randomUUID()));
        fournisseurs.add(reels.get(2));
        List<UUID> enUneFois = enUneFois(locataire);

        // Act
        List<ArticleConditionneVue> parLots = conditionnes.articlesDesDenrees(locataire, fournisseurs, denrees);

        // Assert
        assertThat(enUneFois).hasSize(1_200 * 3 * 2);
        assertThat(parLots).extracting(ArticleConditionneVue::id).containsExactlyElementsOf(enUneFois);
    }

    /** VF-87 : au-delà de 65 535 identifiants demandés, la lecture est servie par lots. */
    @Test
    void doitServirPlusDeDenreesDemandeesQueLaLimiteDuPilote() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        List<UUID> reels = List.of(UUID.randomUUID());
        Set<UUID> denrees = new HashSet<>(inscrire(locataire, 2, reels));
        IntStream.range(0, 70_000).forEach(rang -> denrees.add(UUID.randomUUID()));

        // Act
        List<ArticleConditionneVue> parLots = conditionnes.articlesDesDenrees(locataire, Set.copyOf(reels), denrees);

        // Assert
        assertThat(parLots).hasSize(4).extracting(ArticleConditionneVue::id).containsExactlyElementsOf(enUneFois(locataire));
    }

    /**
     * Inscrit, par le propriétaire, {@code nombre} denrées du tenant et, pour chacune, deux articles actifs de chaque fournisseur (codes
     * en casse mêlée : la base les range selon sa collation) et un article retiré ; rend les identifiants des denrées.
     */
    private static Set<UUID> inscrire(LocataireId locataire, int nombre, List<UUID> fournisseurs) {
        proprietaire().sql("INSERT INTO catalogue.denree (locataire_id, id, code, nom, categorie_id, unite_principale_id) "
                        + "SELECT :l, gen_random_uuid(), 'D-' || g, 'Denrée ' || g, gen_random_uuid(), gen_random_uuid() "
                        + "FROM generate_series(1, :n) g")
                .param("l", locataire.valeur()).param("n", nombre).update();
        for (UUID fournisseur : fournisseurs) {
            proprietaire().sql("INSERT INTO catalogue.article_fournisseur (locataire_id, id, denree_id, fournisseur_id, code_produit, "
                            + "format, unite_commande_id, facteur, est_actif) "
                            + "SELECT d.locataire_id, gen_random_uuid(), d.id, :f, c.prefixe || d.code, 'Caisse', gen_random_uuid(), 1, "
                            + "c.actif FROM catalogue.denree d CROSS JOIN (VALUES ('b-', true), ('A-', true), ('z-', false)) "
                            + "c(prefixe, actif) WHERE d.locataire_id = :l")
                    .param("l", locataire.valeur()).param("f", fournisseur).update();
        }
        return Set.copyOf(proprietaire().sql("SELECT id FROM catalogue.denree WHERE locataire_id = :l")
                .param("l", locataire.valeur()).query(UUID.class).list());
    }

    /** Articles actifs du tenant lus en une requête SQL, dans l'ordre du port (denrée, fournisseur, code). */
    private static List<UUID> enUneFois(LocataireId locataire) {
        return proprietaire().sql("SELECT a.id FROM catalogue.denree d JOIN catalogue.article_fournisseur a "
                        + "ON a.locataire_id = d.locataire_id AND a.denree_id = d.id "
                        + "WHERE d.locataire_id = :l AND a.est_actif ORDER BY d.id, a.fournisseur_id, a.code_produit")
                .param("l", locataire.valeur()).query(UUID.class).list();
    }
}
