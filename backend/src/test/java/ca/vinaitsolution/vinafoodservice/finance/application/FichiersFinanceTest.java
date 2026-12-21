package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.JoindrePieceCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ExportFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FichierPieceJointeVue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Binaires portés par la finance (VF-41) : égalité sur le contenu des octets et non sur le tableau, octets copiés à l'entrée comme à la
 * sortie, trace qui donne une taille et jamais le contenu, l'auteur ni le nom reçu.
 */
class FichiersFinanceTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID DEMANDE = UUID.randomUUID();
    private static final Acteur CHEF = new Acteur("chef");

    private static byte[] octets() {
        return new byte[] {7, 8, 9};
    }

    private static JoindrePieceCommande commande() {
        return new JoindrePieceCommande(LOCATAIRE, DEMANDE, "soumission.pdf", octets(), CHEF);
    }

    static Stream<Arguments> binaires() {
        return Stream.of(
                Arguments.of(commande(), commande(), List.of(
                        new JoindrePieceCommande(new LocataireId(UUID.randomUUID()), DEMANDE, "soumission.pdf", octets(), CHEF),
                        new JoindrePieceCommande(LOCATAIRE, UUID.randomUUID(), "soumission.pdf", octets(), CHEF),
                        new JoindrePieceCommande(LOCATAIRE, DEMANDE, "autre.pdf", octets(), CHEF),
                        new JoindrePieceCommande(LOCATAIRE, DEMANDE, "soumission.pdf", new byte[] {7, 8, 0}, CHEF),
                        new JoindrePieceCommande(LOCATAIRE, DEMANDE, "soumission.pdf", octets(), new Acteur("gerant")))),
                Arguments.of(new FichierPieceJointeVue("a.pdf", "application/pdf", octets()),
                        new FichierPieceJointeVue("a.pdf", "application/pdf", octets()), List.of(
                                new FichierPieceJointeVue("b.pdf", "application/pdf", octets()),
                                new FichierPieceJointeVue("a.pdf", "image/png", octets()),
                                new FichierPieceJointeVue("a.pdf", "application/pdf", new byte[] {7}))),
                Arguments.of(new ExportFinanceVue("a.csv", "text/csv", octets()), new ExportFinanceVue("a.csv", "text/csv", octets()),
                        List.of(new ExportFinanceVue("b.csv", "text/csv", octets()),
                                new ExportFinanceVue("a.csv", "application/pdf", octets()),
                                new ExportFinanceVue("a.csv", "text/csv", new byte[] {7}))));
    }

    @ParameterizedTest
    @MethodSource("binaires")
    void doitComparerLeContenuDesOctetsEtChaqueAutreDonnee(Object binaire, Object identique, List<Object> differents) {
        // Act
        boolean egaux = binaire.equals(identique);

        // Assert
        assertThat(egaux).isTrue();
        assertThat(binaire).hasSameHashCodeAs(identique);
        assertThat(differents).noneMatch(binaire::equals).noneMatch(different -> different.hashCode() == binaire.hashCode());
        assertThat(binaire).isNotEqualTo("autre type");
    }

    @Test
    void doitTracerUneTailleSansLeContenuNiLAuteurNiLeNomRecu() {
        // Arrange
        List<Object> binaires = List.of(commande(), new FichierPieceJointeVue("a.pdf", "application/pdf", octets()),
                new ExportFinanceVue("a.csv", "text/csv", octets()));

        // Act
        List<String> traces = binaires.stream().map(Object::toString).toList();

        // Assert
        assertThat(traces).containsExactly("JoindrePieceCommande[demande=" + DEMANDE + ", octets=3]",
                "FichierPieceJointeVue[nom=a.pdf, typeMedia=application/pdf, octets=3]", "ExportFinanceVue[a.csv, text/csv, 3 octets]");
    }

    @Test
    void doitCopierLesOctetsRecusEtRendus() {
        // Arrange
        byte[] recus = octets();
        JoindrePieceCommande commande = new JoindrePieceCommande(LOCATAIRE, DEMANDE, "a.pdf", recus, CHEF);
        FichierPieceJointeVue fichier = new FichierPieceJointeVue("a.pdf", "application/pdf", recus);
        ExportFinanceVue export = new ExportFinanceVue("a.csv", "text/csv", recus);

        // Act
        Stream.of(recus, commande.octets(), fichier.contenu(), export.contenu()).forEach(tableau -> tableau[0] = 0);

        // Assert
        assertThat(List.of(commande.octets(), fichier.contenu(), export.contenu())).allSatisfy(
                conserve -> assertThat(conserve).containsExactly(octets()));
    }
}
