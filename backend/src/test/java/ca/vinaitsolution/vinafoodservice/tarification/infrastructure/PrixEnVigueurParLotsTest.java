package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur.PrixEnVigueurAdaptateur;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.enregistrement.PrixEnVigueurEnregistrement;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Prix en vigueur lus par lots de 1 000 articles (VF-87) : une requête par lot, chaque article dans un seul lot, prix des lots
 * fusionnés. Le dépôt simulé rend un prix de 1 $ par article demandé, sauf pour les articles marqués sans prix.
 */
class PrixEnVigueurParLotsTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final LocalDate JOUR = LocalDate.of(2026, 12, 23);
    private static final UUID SANS_PRIX = new UUID(0xA0, 0);

    private final List<Collection<UUID>> demandes = new ArrayList<>();
    private final PrixEnVigueurAdaptateur adaptateur = new PrixEnVigueurAdaptateur((locataire, articles, jour) -> {
        demandes.add(articles);
        return articles.stream().filter(article -> !article.equals(SANS_PRIX))
                .map(article -> new PrixEnVigueurEnregistrement(article, BigDecimal.ONE)).toList();
    }, mock(PorteeLocataire.class));

    @Test
    void doitDecouperParLotsDeMilleArticles() {
        // Arrange
        Set<ArticleId> articles = IntStream.range(0, 2_001).mapToObj(rang -> new ArticleId(new UUID(0xA1, rang)))
                .collect(Collectors.toSet());

        // Act
        Map<ArticleId, Montant> prix = adaptateur.prix(LOCATAIRE, articles, JOUR);

        // Assert
        assertThat(demandes).extracting(Collection::size).containsExactly(1_000, 1_000, 1);
        assertThat(demandes.stream().flatMap(Collection::stream).collect(Collectors.toSet()))
                .hasSize(2_001).isEqualTo(articles.stream().map(ArticleId::valeur).collect(Collectors.toSet()));
        assertThat(prix).hasSize(2_001).containsEntry(new ArticleId(new UUID(0xA1, 2_000)), new Montant(BigDecimal.ONE));
    }

    @Test
    void doitLireEnUneRequeteSousUnLotEtOmettreLArticleSansPrix() {
        // Arrange
        ArticleId avecPrix = new ArticleId(new UUID(0xA1, 1));
        Set<ArticleId> articles = new HashSet<>(Set.of(avecPrix, new ArticleId(SANS_PRIX)));

        // Act
        Map<ArticleId, Montant> prix = adaptateur.prix(LOCATAIRE, articles, JOUR);

        // Assert
        assertThat(demandes).singleElement().satisfies(lot -> assertThat(lot).containsExactlyInAnyOrder(avecPrix.valeur(), SANS_PRIX));
        assertThat(prix).containsExactly(Map.entry(avecPrix, new Montant(BigDecimal.ONE)));
    }

    @Test
    void doitNeRienDemanderSansArticle() {
        // Act
        Map<ArticleId, Montant> prix = adaptateur.prix(LOCATAIRE, Set.of(), JOUR);

        // Assert
        assertThat(prix).isEmpty();
        assertThat(demandes).isEmpty();
    }
}
