package ca.vinaitsolution.vinafoodservice.tarification.domaine;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.LigneNonEnQuarantaine;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ErreurLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Examen;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.MotifRejet;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.StatutLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Variation;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Ligne d'une liste de prix (VF-03, CA-4, CA-5 et CA-7) : saisie tronquée, contrôle de variation, examen. */
class LignePrixTest {

    private static final ArticleRetenu ARTICLE = TarificationFabrique.article("DN-1");
    private static final Examen ACCEPTATION = new Examen(TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT, Optional.empty());

    @Test
    void doitTronquerLaSaisieAQuaranteCaracteres() {
        // Act
        LignePrix.Saisie saisie = new LignePrix.Saisie("C".repeat(41), "9".repeat(50));

        // Assert
        assertThat(saisie).extracting(LignePrix.Saisie::codeProduit, LignePrix.Saisie::prix)
                .containsExactly("C".repeat(40), "9".repeat(40));
    }

    @Test
    void doitConserverUneSaisieDeQuaranteCaracteresEtRemplacerUneSaisieAbsenteParDuVide() {
        // Act
        LignePrix.Saisie saisie = new LignePrix.Saisie("C".repeat(40), null);

        // Assert
        assertThat(saisie).extracting(LignePrix.Saisie::codeProduit, LignePrix.Saisie::prix).containsExactly("C".repeat(40), "");
    }

    @Test
    void doitPorterLesErreursDUneLigneErroneeSansPrix() {
        // Arrange
        List<ErreurLigne> erreurs = new ArrayList<>(List.of(new ErreurLigne(Optional.of("prix"), TarificationFabrique.PRIX_INVALIDE)));

        // Act
        LignePrix ligne = LignePrix.erronee(4, new LignePrix.Saisie("X", "abc"), erreurs);

        // Assert
        assertThat(ligne).extracting(LignePrix::numero, LignePrix::statut, LignePrix::controle, LignePrix::erreurs, LignePrix::examen)
                .containsExactly(4, StatutLigne.EN_ERREUR, Optional.empty(), List.copyOf(erreurs), Optional.empty());
    }

    @Test
    void doitAppliquerUneLigneSansPrixAnterieur() {
        // Act
        LignePrix ligne = controlee(Optional.empty(), "12.73", 25);

        // Assert
        assertThat(ligne).extracting(LignePrix::statut, l -> l.controle().orElseThrow().variation(), LignePrix::erreurs)
                .containsExactly(StatutLigne.APPLIQUEE, Optional.empty(), List.of());
    }

    @ParameterizedTest
    @CsvSource({"12.73, 28, APPLIQUEE, 27.3", "12.73, 27, EN_QUARANTAINE, 27.3", "12.5, 25, APPLIQUEE, 25.0",
            "7.49, 25, EN_QUARANTAINE, -25.1", "7.5, 25, APPLIQUEE, -25.0"})
    void doitMettreEnQuarantaineUneVariationQuiDepasseLeSeuil(String prix, int seuil, StatutLigne attendu, BigDecimal variation) {
        // Act
        LignePrix ligne = controlee(Optional.of("10"), prix, seuil);

        // Assert
        assertThat(ligne).extracting(LignePrix::statut, l -> l.controle().orElseThrow().variation())
                .containsExactly(attendu, Optional.of(new Variation(variation)));
    }

    @Test
    void doitConserverLArticleLePrixEtLAncienPrixDuControle() {
        // Act
        LignePrix ligne = controlee(Optional.of("10"), "11", 25);

        // Assert
        assertThat(ligne.controle()).get().extracting(LignePrix.Controle::article, LignePrix.Controle::prix, LignePrix.Controle::ancien)
                .containsExactly(ARTICLE, TarificationFabrique.montant("11"), Optional.of(TarificationFabrique.montant("10")));
    }

    @Test
    void doitAccepterUneLigneEnQuarantaine() {
        // Arrange
        LignePrix ligne = TarificationFabrique.enQuarantaine(2, "DN-2");

        // Act
        LignePrix examinee = ligne.examiner(ACCEPTATION);

        // Assert
        assertThat(examinee).extracting(LignePrix::numero, LignePrix::statut, LignePrix::controle, LignePrix::examen)
                .containsExactly(2, StatutLigne.ACCEPTEE, ligne.controle(), Optional.of(ACCEPTATION));
    }

    @Test
    void doitRejeterUneLigneEnQuarantaineAvecUnMotif() {
        // Arrange
        Examen rejet = new Examen(TarificationFabrique.AUTEUR, TarificationFabrique.INSTANT, Optional.of(new MotifRejet("Hors contrat")));

        // Act
        LignePrix examinee = TarificationFabrique.enQuarantaine(2, "DN-2").examiner(rejet);

        // Assert
        assertThat(examinee).extracting(LignePrix::statut, LignePrix::examen).containsExactly(StatutLigne.REJETEE, Optional.of(rejet));
    }

    @Test
    void doitRefuserDExaminerUneLigneQuiNAttendPasDExamen() {
        // Arrange
        LignePrix acceptee = TarificationFabrique.enQuarantaine(2, "DN-2").examiner(ACCEPTATION);

        // Act & Assert
        assertThatExceptionOfType(LigneNonEnQuarantaine.class).isThrownBy(() -> acceptee.examiner(ACCEPTATION));
    }

    @Test
    void doitRefuserDExaminerUneLigneAppliquee() {
        // Arrange
        LignePrix appliquee = TarificationFabrique.appliquee(1, "DN-1", "4");

        // Act & Assert
        assertThatExceptionOfType(LigneNonEnQuarantaine.class).isThrownBy(() -> appliquee.examiner(ACCEPTATION));
    }

    private static LignePrix controlee(Optional<String> ancien, String prix, int seuil) {
        return LignePrix.controlee(1, new LignePrix.Saisie("DN-1", prix), new LignePrix.Controle(ARTICLE, TarificationFabrique.montant(prix),
                ancien.map(TarificationFabrique::montant), Optional.of(new Variation(BigDecimal.TEN))), new SeuilVariation(seuil));
    }
}
