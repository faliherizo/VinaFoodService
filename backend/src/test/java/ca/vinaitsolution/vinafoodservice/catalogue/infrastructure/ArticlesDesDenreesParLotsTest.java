package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleConditionneVue;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.adaptateur.RepertoireArticlesAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.DecoupageParLots;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Articles des denrées lus par lots de 1 000 denrées et de 1 000 fournisseurs (VF-87). La base simulée rend, pour chaque requête, les
 * articles des seules paires réelles (denrée, fournisseur) de ses lots, dans l'ordre d'inscription des paires ; deux codes par paire,
 * dont l'ordre (« Z » avant « A », comme une collation) ne doit jamais être recalculé.
 */
class ArticlesDesDenreesParLotsTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());

    private final List<Map<String, Collection<?>>> requetes = new ArrayList<>();
    private final Set<UUID> denreesReelles = new LinkedHashSet<>();
    private final Set<UUID> fournisseursReels = new LinkedHashSet<>();
    private final RepertoireArticlesAdaptateur adaptateur = new RepertoireArticlesAdaptateur(baseSimulee(), mock(PorteeLocataire.class));

    @Test
    void doitDecouperParLotsDeMilleDenreesEtDeMilleFournisseursEtRangerLeTout() {
        // Arrange
        Set<UUID> denrees = identifiants(0xD0, 1_001);
        Set<UUID> fournisseurs = identifiants(0xF0, 1_001);
        denreesReelles.addAll(List.of(premier(denrees), dernier(denrees)));
        fournisseursReels.addAll(List.of(premier(fournisseurs), dernier(fournisseurs)));

        // Act
        List<ArticleConditionneVue> articles = adaptateur.articlesDesDenrees(LOCATAIRE, fournisseurs, denrees);

        // Assert
        assertThat(requetes).extracting(requete -> requete.get("denrees").size(), requete -> requete.get("fournisseurs").size())
                .containsExactly(tuple(1_000, 1_000), tuple(1_000, 1), tuple(1, 1_000), tuple(1, 1));
        assertThat(articles).hasSize(8).doesNotHaveDuplicates()
                .isSortedAccordingTo(Comparator.comparing(ArticleConditionneVue::denreeId, DecoupageParLots.ORDRE_UUID)
                        .thenComparing(ArticleConditionneVue::fournisseurId, DecoupageParLots.ORDRE_UUID));
        assertThat(articles).extracting(ArticleConditionneVue::codeProduit).containsExactly("Z", "A", "Z", "A", "Z", "A", "Z", "A");
    }

    /** L'ordre du port ne dépend ni du SGBD ni du nombre de lots : même une seule requête est rangée par ORDRE_UUID. */
    @Test
    void doitRangerUnSeulLotSelonLOrdreDuPortEtGarderLOrdreDesCodes() {
        // Arrange
        UUID denree = new UUID(0xD0, 1);
        UUID fournisseurPetit = new UUID(0xF0, 1);
        UUID fournisseurGrand = new UUID(0x80000000000000F0L, 2);
        denreesReelles.add(denree);
        fournisseursReels.addAll(List.of(fournisseurGrand, fournisseurPetit));

        // Act
        List<ArticleConditionneVue> articles = adaptateur.articlesDesDenrees(LOCATAIRE, new LinkedHashSet<>(fournisseursReels),
                Set.of(denree));

        // Assert
        assertThat(requetes).singleElement();
        assertThat(articles).extracting(ArticleConditionneVue::fournisseurId, ArticleConditionneVue::codeProduit)
                .containsExactly(tuple(fournisseurPetit, "Z"), tuple(fournisseurPetit, "A"), tuple(fournisseurGrand, "Z"),
                        tuple(fournisseurGrand, "A"));
    }

    @Test
    void doitNeRienDemanderSansDenree() {
        // Act
        List<ArticleConditionneVue> articles = adaptateur.articlesDesDenrees(LOCATAIRE, Set.of(new UUID(0xF0, 1)), Set.of());

        // Assert
        assertThat(articles).isEmpty();
        assertThat(requetes).isEmpty();
    }

    @Test
    void doitNeRienDemanderSansFournisseur() {
        // Act
        List<ArticleConditionneVue> articles = adaptateur.articlesDesDenrees(LOCATAIRE, Set.of(), Set.of(new UUID(0xD0, 1)));

        // Assert
        assertThat(articles).isEmpty();
        assertThat(requetes).isEmpty();
    }

    /** {@code EntityManager} simulé : retient les listes liées de chaque requête et rend les articles des paires réelles du lot. */
    @SuppressWarnings("unchecked")
    private EntityManager baseSimulee() {
        EntityManager entites = mock(EntityManager.class);
        TypedQuery<ArticleConditionneVue> requete = mock(TypedQuery.class);
        Map<String, Collection<?>> parametres = new HashMap<>();
        when(entites.createQuery(anyString(), eq(ArticleConditionneVue.class))).thenAnswer(appel -> {
            parametres.clear();
            return requete;
        });
        when(requete.setParameter(anyString(), any())).thenAnswer(appel -> {
            if (appel.getArgument(1) instanceof Collection<?> liste) {
                parametres.put(appel.getArgument(0), liste);
            }
            return requete;
        });
        when(requete.getResultList()).thenAnswer(appel -> {
            requetes.add(Map.copyOf(parametres));
            Stream<UUID> denrees = denreesReelles.stream().filter(parametres.get("denrees")::contains);
            List<UUID> fournisseurs = fournisseursReels.stream().filter(parametres.get("fournisseurs")::contains).toList();
            return denrees.flatMap(denree -> fournisseurs.stream().flatMap(fournisseur -> Stream.of("Z", "A").map(code ->
                    new ArticleConditionneVue(UUID.randomUUID(), denree, fournisseur, code, "Caisse", BigDecimal.ONE)))).toList();
        });
        return entites;
    }

    /** {@code nombre} identifiants dans un ordre d'itération connu : le premier lot reçoit les 1 000 premiers. */
    private static Set<UUID> identifiants(long prefixe, int nombre) {
        Set<UUID> identifiants = new LinkedHashSet<>();
        IntStream.range(0, nombre).forEach(rang -> identifiants.add(new UUID(prefixe, nombre - rang)));
        return identifiants;
    }

    private static UUID premier(Set<UUID> identifiants) {
        return identifiants.iterator().next();
    }

    private static UUID dernier(Set<UUID> identifiants) {
        return identifiants.stream().reduce((avant, apres) -> apres).orElseThrow();
    }
}
