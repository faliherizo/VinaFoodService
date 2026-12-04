package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.AllergeneDenreeJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.ArticleFournisseurJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.ConversionUniteJpa;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.persistance.jpa.NutrimentDenreeJpa;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Égalité des lignes des collections d'une denrée : Hibernate les tient en ensembles, deux lignes ne sont égales que si toutes leurs
 * colonnes concordent, les décimaux comparés par valeur (18 et 18.000000 relus de la base sont la même ligne) ; sinon une
 * modification serait ignorée, ou une ligne relue réécrite à chaque enregistrement. Un article est une entité : il est égal à
 * lui-même par son seul identifiant, quel que soit son conditionnement (le retrait le met à jour sur place).
 */
class LignesDenreeJpaTest {

    private static final UUID TENANT = UUID.randomUUID();
    private static final UUID VALEUR = UUID.randomUUID();
    private static final UUID ARTICLE = UUID.randomUUID();
    private static final ArticleFournisseurJpa.Produit PRODUIT = new ArticleFournisseurJpa.Produit(VALEUR, "DN-1");
    private static final ArticleFournisseurJpa.Conditionnement CAISSE = new ArticleFournisseurJpa.Conditionnement("Caisse", VALEUR,
            new BigDecimal("18"), true);

    static Stream<Arguments> comparaisons() {
        AllergeneDenreeJpa allergene = new AllergeneDenreeJpa(TENANT, VALEUR, "CONTIENT");
        ConversionUniteJpa conversion = new ConversionUniteJpa(TENANT, VALEUR, new BigDecimal("18"));
        NutrimentDenreeJpa nutriment = new NutrimentDenreeJpa(TENANT, "SODIUM", new BigDecimal("120"));
        ArticleFournisseurJpa article = new ArticleFournisseurJpa(TENANT, ARTICLE, PRODUIT, CAISSE);
        return Stream.of(
                Arguments.of(allergene, new AllergeneDenreeJpa(TENANT, VALEUR, "CONTIENT"), true),
                Arguments.of(allergene, new AllergeneDenreeJpa(UUID.randomUUID(), VALEUR, "CONTIENT"), false),
                Arguments.of(allergene, new AllergeneDenreeJpa(TENANT, UUID.randomUUID(), "CONTIENT"), false),
                Arguments.of(allergene, new AllergeneDenreeJpa(TENANT, VALEUR, "TRACES"), false),
                Arguments.of(allergene, "CONTIENT", false),
                Arguments.of(conversion, new ConversionUniteJpa(TENANT, VALEUR, new BigDecimal("18.000000")), true),
                Arguments.of(conversion, new ConversionUniteJpa(UUID.randomUUID(), VALEUR, new BigDecimal("18")), false),
                Arguments.of(conversion, new ConversionUniteJpa(TENANT, UUID.randomUUID(), new BigDecimal("18")), false),
                Arguments.of(conversion, new ConversionUniteJpa(TENANT, VALEUR, new BigDecimal("19")), false),
                Arguments.of(conversion, "18", false),
                Arguments.of(nutriment, new NutrimentDenreeJpa(TENANT, "SODIUM", new BigDecimal("120.000")), true),
                Arguments.of(nutriment, new NutrimentDenreeJpa(UUID.randomUUID(), "SODIUM", new BigDecimal("120")), false),
                Arguments.of(nutriment, new NutrimentDenreeJpa(TENANT, "FER", new BigDecimal("120")), false),
                Arguments.of(nutriment, new NutrimentDenreeJpa(TENANT, "SODIUM", new BigDecimal("121")), false),
                Arguments.of(nutriment, "SODIUM", false),
                Arguments.of(article, new ArticleFournisseurJpa(TENANT, ARTICLE, PRODUIT,
                        new ArticleFournisseurJpa.Conditionnement("Caisse", VALEUR, new BigDecimal("18"), false)), true),
                Arguments.of(article, new ArticleFournisseurJpa(TENANT, UUID.randomUUID(), PRODUIT, CAISSE), false),
                Arguments.of(article, "DN-1", false));
    }

    @ParameterizedTest
    @MethodSource("comparaisons")
    void doitComparerToutesLesColonnesEtLesDecimauxParValeur(Object ligne, Object autre, boolean egal) {
        // Act
        boolean estEgal = ligne.equals(autre) && ligne.hashCode() == autre.hashCode();

        // Assert
        assertThat(estEgal).isEqualTo(egal);
    }
}
