package ca.vinaitsolution.vinafoodservice.catalogue.domaine;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleDejaReference;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.ArticleIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CatalogueHorsPortee;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CodeDenreeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeIntrouvable;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.DenreeRetiree;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.PlafondArticlesAtteint;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique.PolitiqueValeursQuotidiennes;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.politique.PolitiqueValeursQuotidiennesSanteCanada;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.Nutriment;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Valeurs quotidiennes canadiennes (EF-30, ADR 0104) et codes stables des refus du catalogue. */
class PolitiqueValeursQuotidiennesSanteCanadaTest {

    private final PolitiqueValeursQuotidiennes politique = new PolitiqueValeursQuotidiennesSanteCanada();

    @Test
    void doitPublierSaReference() {
        // Act
        String reference = politique.reference();

        // Assert
        assertThat(reference).isEqualTo("SANTE_CANADA");
    }

    @Test
    void doitCalculerLePourcentageDesNutrimentsQuiOntUneValeurQuotidienne() {
        // Arrange
        Map<Nutriment, BigDecimal> quantites = Map.of(Nutriment.LIPIDES, new BigDecimal("15"), Nutriment.SODIUM, new BigDecimal("1150"),
                Nutriment.FIBRES, new BigDecimal("7"), Nutriment.SUCRES, new BigDecimal("12.4"), Nutriment.POTASSIUM, new BigDecimal("340"),
                Nutriment.CALCIUM, new BigDecimal("130"), Nutriment.FER, new BigDecimal("0.09"), Nutriment.ENERGIE, new BigDecimal("120"),
                Nutriment.PROTEINES, new BigDecimal("23"));

        // Act
        Map<Nutriment, Integer> pourcentages = politique.pourcentages(quantites);

        // Assert
        assertThat(pourcentages).containsExactlyInAnyOrderEntriesOf(Map.of(Nutriment.LIPIDES, 20, Nutriment.SODIUM, 50,
                Nutriment.FIBRES, 25, Nutriment.SUCRES, 12, Nutriment.POTASSIUM, 10, Nutriment.CALCIUM, 10, Nutriment.FER, 1));
    }

    @Test
    void doitAjouterLesTransAuxSaturesSurLaLigneDesSatures() {
        // Arrange
        Map<Nutriment, BigDecimal> quantites = Map.of(Nutriment.LIPIDES_SATURES, new BigDecimal("3"),
                Nutriment.LIPIDES_TRANS, new BigDecimal("1"));

        // Act
        Map<Nutriment, Integer> pourcentages = politique.pourcentages(quantites);

        // Assert
        assertThat(pourcentages).containsExactlyEntriesOf(Map.of(Nutriment.LIPIDES_SATURES, 20));
    }

    @Test
    void doitCompterLesSaturesSeulsSansTransDeclares() {
        // Act
        Map<Nutriment, Integer> pourcentages = politique.pourcentages(Map.of(Nutriment.LIPIDES_SATURES, new BigDecimal("2")));

        // Assert
        assertThat(pourcentages).containsExactlyEntriesOf(Map.of(Nutriment.LIPIDES_SATURES, 10));
    }

    @Test
    void doitTaireLaLigneDesSaturesQuandSeulsLesTransSontDeclares() {
        // Act
        Map<Nutriment, Integer> pourcentages = politique.pourcentages(Map.of(Nutriment.LIPIDES_TRANS, new BigDecimal("1")));

        // Assert
        assertThat(pourcentages).isEmpty();
    }

    @Test
    void doitPorterUnCodeStablePourChaqueRefusDuCatalogue() {
        // Act
        List<String> codes = Stream.of(new DenreeIntrouvable(), new ArticleIntrouvable(), new CodeDenreeDejaUtilise(), new DenreeRetiree(),
                new ArticleDejaReference(), new PlafondArticlesAtteint(), new CatalogueHorsPortee()).map(ExceptionMetier::code).toList();

        // Assert
        assertThat(codes).containsExactly("catalogue.denree.introuvable", "catalogue.article.introuvable",
                "catalogue.denree.code-deja-utilise", "catalogue.denree.retiree", "catalogue.article.deja-reference",
                "catalogue.article.trop-nombreux", "catalogue.portee.refusee");
    }
}
