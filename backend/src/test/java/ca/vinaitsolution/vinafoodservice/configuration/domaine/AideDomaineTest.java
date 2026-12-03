package ca.vinaitsolution.vinafoodservice.configuration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ComplementAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.BlocAide;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.CleEcran;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Compléments d'aide (MT-11, règles 4 et 5) : clé d'écran, blocs, liens sûrs, fr-CA requis, erreurs désignant leur bloc. */
class AideDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final CleEcran CAS = new CleEcran("cas");
    private static final BlocAide.Paragraphe POSTE = new BlocAide.Paragraphe("Joindre l'équipe d'antibiogouvernance au poste 1234.");

    private static List<ErreurChamp> erreurs(Map<String, List<BlocAide>> blocs) {
        try {
            new ComplementAide(LOCATAIRE, CAS, blocs);
            return List.of();
        } catch (ValidationEchouee refus) {
            return refus.erreurs();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"cas", "patientsFiche", "eclosion.detail", "a-1"})
    void doitAdmettreUneCleDEcran(String cle) {
        // Act
        CleEcran ecran = new CleEcran(cle);

        // Assert
        assertThat(ecran.valeur()).isEqualTo(cle);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "1cas", "cas/fiche", "c a s", "abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxyzabcdefghi"})
    void doitRefuserUneCleDEcranMalFormee(String cle) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CleEcran(cle))
                .satisfies(erreur -> assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("cle", CleEcran.INVALIDE)));
    }

    @Test
    void doitConserverLesBlocsDesDeuxLangues() {
        // Act
        ComplementAide complement = new ComplementAide(LOCATAIRE, CAS, Map.of("fr-CA", List.of(POSTE, new BlocAide.Lien("Guide", "/aide")),
                "en-CA", List.of(new BlocAide.Lien("Guide", "https://intranet.exemple.ca/vinafood"))));

        // Assert
        assertThat(complement.blocs()).containsOnlyKeys("fr-CA", "en-CA");
        assertThat(complement.blocs().get("fr-CA")).hasSize(2);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"javascript:alert(1)", "data:text/html,x", "http://intranet.exemple.ca", "//autre-hote.exemple", "/\\autre-hote.exemple",
            "https://intranet.exemple.ca\\@autre-hote.exemple", "https://", "fichier.html"})
    void doitRefuserUnLienQuiNEstNiHttpsNiInterne(String adresse) {
        // Act
        List<ErreurChamp> refus = erreurs(Map.of("fr-CA", List.of(POSTE, new BlocAide.Lien("Voir", adresse))));

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("blocs.fr-CA[1].adresse", ComplementAide.LIEN_INVALIDE));
    }

    @Test
    void doitDesignerChaqueChampFautifDesBlocs() {
        // Act
        List<ErreurChamp> refus = erreurs(Map.of("fr-CA", List.of(new BlocAide.Paragraphe(" "), new BlocAide.Lien("", "/aide"),
                new BlocAide.Paragraphe("x".repeat(2001)))));

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("blocs.fr-CA[0].texte", ComplementAide.TEXTE_INVALIDE),
                new ErreurChamp("blocs.fr-CA[1].libelle", ComplementAide.LIBELLE_INVALIDE),
                new ErreurChamp("blocs.fr-CA[2].texte", ComplementAide.TEXTE_INVALIDE));
    }

    @Test
    void doitExigerLeFrancaisEtRefuserUneLangueInconnue() {
        // Act
        List<ErreurChamp> refus = erreurs(Map.of("en-CA", List.of(POSTE), "es-MX", List.of(POSTE)));

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("blocs.fr-CA", ComplementAide.FRANCAIS_REQUIS),
                new ErreurChamp("blocs.es-MX", ComplementAide.LANGUE_INCONNUE));
    }

    @Test
    void doitBornerLeNombreDeBlocsParLangue() {
        // Act
        List<ErreurChamp> refus = erreurs(Map.of("fr-CA", Collections.nCopies(21, POSTE)));

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("blocs.fr-CA", ComplementAide.TROP_DE_BLOCS));
    }

    @Test
    void doitRefuserUnLibelleDeLienTropLong() {
        // Act
        List<ErreurChamp> refus = erreurs(Map.of("fr-CA", List.of(new BlocAide.Lien("x".repeat(121), "/aide"))));

        // Assert
        assertThat(refus).containsExactly(new ErreurChamp("blocs.fr-CA[0].libelle", ComplementAide.LIBELLE_INVALIDE));
    }

    @Test
    void doitExigerLesChampsDesBlocs() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new BlocAide.Lien("Guide", null));
    }

    @Test
    void doitExigerLeTexteDUnParagraphe() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new BlocAide.Paragraphe(null));
    }
}
