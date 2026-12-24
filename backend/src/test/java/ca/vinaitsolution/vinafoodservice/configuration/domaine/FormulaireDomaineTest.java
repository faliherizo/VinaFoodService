package ca.vinaitsolution.vinafoodservice.configuration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.AucunBrouillon;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.CodeFormulaireDejaUtilise;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.FormulaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.PublicationParAuteur;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ChampFormulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ContraintesChamp;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.FormulaireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.Signature;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.TypeChamp;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.VersionFormulaire;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.FormulaireFabrique;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Formulaires d'événement (MT-06 b, règles 1 à 3) : champs cohérents, versions, publication par une autre personne. */
class FormulaireDomaineTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Optional<Integer> AUCUNE_LONGUEUR = Optional.empty();

    @Test
    void doitPublierLeBrouillonParUneAutrePersonne() {
        // Arrange
        Formulaire formulaire = FormulaireFabrique.formulaire(LOCATAIRE, "iso");

        // Act
        formulaire.publier(new Signature(FormulaireFabrique.APPROBATRICE, FormulaireFabrique.LE));

        // Assert
        assertThat(formulaire.versionPubliee()).get().satisfies(version -> {
            assertThat(version.numero()).isEqualTo(1);
            assertThat(version.estPubliee()).isTrue();
        });
        assertThat(formulaire.locataire()).isEqualTo(LOCATAIRE);
        assertThat(formulaire.libelles()).containsEntry("fr-CA", "HACCP");
    }

    @Test
    void doitRefuserLaPublicationParLAuteurDuBrouillon() {
        // Arrange
        Formulaire formulaire = FormulaireFabrique.formulaire(LOCATAIRE, "iso");

        // Act & Assert
        assertThatExceptionOfType(PublicationParAuteur.class).isThrownBy(() -> formulaire.publier(new Signature(FormulaireFabrique.AUTEURE,
                FormulaireFabrique.LE)));
    }

    @Test
    void doitRefuserDePublierSansBrouillon() {
        // Arrange
        Formulaire formulaire = FormulaireFabrique.publie(LOCATAIRE, "iso");

        // Act & Assert
        assertThatExceptionOfType(AucunBrouillon.class).isThrownBy(() -> formulaire.publier(new Signature(FormulaireFabrique.APPROBATRICE,
                FormulaireFabrique.LE)));
    }

    @Test
    void doitOuvrirLaVersionSuivanteApresUnePublicationEtGarderLaPrecedente() {
        // Arrange
        Formulaire formulaire = FormulaireFabrique.publie(LOCATAIRE, "iso");
        Signature redaction = new Signature(FormulaireFabrique.AUTEURE, FormulaireFabrique.LE);

        // Act
        formulaire.rediger(FormulaireFabrique.champs().subList(0, 2), redaction);

        // Assert
        assertThat(formulaire.versions()).extracting(VersionFormulaire::numero).containsExactly(1, 2);
        assertThat(formulaire.versionPubliee()).get().extracting(VersionFormulaire::numero).isEqualTo(1);
        assertThat(formulaire.version(1)).get().extracting(version -> version.champs().size()).isEqualTo(5);
        assertThat(formulaire.version(3)).isEmpty();
    }

    @Test
    void doitRemplacerLeBrouillonCourant() {
        // Arrange
        Formulaire formulaire = FormulaireFabrique.formulaire(LOCATAIRE, "iso");

        // Act
        formulaire.rediger(FormulaireFabrique.champs().subList(0, 1), new Signature(FormulaireFabrique.APPROBATRICE, FormulaireFabrique.LE));

        // Assert
        assertThat(formulaire.versions()).singleElement().satisfies(version -> {
            assertThat(version.champs()).hasSize(1);
            assertThat(version.redaction().acteur()).isEqualTo(FormulaireFabrique.APPROBATRICE);
        });
        assertThat(formulaire.versionPubliee()).isEmpty();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("coherences")
    void doitJugerLaCoherenceDesContraintesAvecLeType(String cas, TypeChamp type, ContraintesChamp contraintes, boolean attendue) {
        // Act
        boolean coherente = ChampFormulaire.estCoherent(type, contraintes);

        // Assert
        assertThat(coherente).isEqualTo(attendue);
    }

    static Stream<Arguments> coherences() {
        Optional<UUID> catalogue = Optional.of(UUID.randomUUID());
        Optional<BigDecimal> un = Optional.of(BigDecimal.ONE);
        Optional<BigDecimal> deux = Optional.of(BigDecimal.TWO);
        return Stream.of(
                Arguments.of("texte borné", TypeChamp.TEXTE, new ContraintesChamp(Optional.of(2000), Optional.empty(), Optional.empty(), Optional.empty()), true),
                Arguments.of("texte trop long", TypeChamp.TEXTE, new ContraintesChamp(Optional.of(2001), Optional.empty(), Optional.empty(), Optional.empty()), false),
                Arguments.of("texte de longueur nulle", TypeChamp.TEXTE, new ContraintesChamp(Optional.of(0), Optional.empty(), Optional.empty(), Optional.empty()), false),
                Arguments.of("longueur sur un nombre", TypeChamp.NOMBRE, new ContraintesChamp(Optional.of(5), Optional.empty(), Optional.empty(), Optional.empty()), false),
                Arguments.of("bornes ordonnées", TypeChamp.NOMBRE, new ContraintesChamp(AUCUNE_LONGUEUR, un, deux, Optional.empty()), true),
                Arguments.of("bornes inversées", TypeChamp.NOMBRE, new ContraintesChamp(AUCUNE_LONGUEUR, deux, un, Optional.empty()), false),
                Arguments.of("minimum seul", TypeChamp.NOMBRE, new ContraintesChamp(AUCUNE_LONGUEUR, un, Optional.empty(), Optional.empty()), true),
                Arguments.of("maximum seul sur une date", TypeChamp.DATE, new ContraintesChamp(AUCUNE_LONGUEUR, Optional.empty(), deux, Optional.empty()), false),
                Arguments.of("liste avec catalogue", TypeChamp.LISTE, new ContraintesChamp(AUCUNE_LONGUEUR, Optional.empty(), Optional.empty(), catalogue), true),
                Arguments.of("liste sans catalogue", TypeChamp.LISTE, ContraintesChamp.AUCUNE, false),
                Arguments.of("catalogue sur un booléen", TypeChamp.BOOLEEN, new ContraintesChamp(AUCUNE_LONGUEUR, Optional.empty(), Optional.empty(), catalogue), false));
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("invalides")
    void doitRefuserUnFormulaireOuUnChampInvalide(ThrowingCallable construction) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> invalides() {
        ChampFormulaire champ = FormulaireFabrique.champs().get(3);
        Signature signature = new Signature(FormulaireFabrique.AUTEURE, FormulaireFabrique.LE);
        Formulaire.Identite identite = new Formulaire.Identite(new FormulaireId(UUID.randomUUID()), LOCATAIRE, "iso");
        return Stream.of(
                () -> new ChampFormulaire("Site", Map.of(), TypeChamp.DATE, false, ContraintesChamp.AUCUNE),
                () -> new ChampFormulaire("site", Map.of(), TypeChamp.LISTE, false, ContraintesChamp.AUCUNE),
                () -> new VersionFormulaire(0, List.of(champ), signature, Optional.empty()),
                () -> new VersionFormulaire(1, List.of(), signature, Optional.empty()),
                () -> new VersionFormulaire(1, Collections.nCopies(VersionFormulaire.CHAMPS_MAXIMUM + 1, champ), signature, Optional.empty()),
                () -> new VersionFormulaire(1, List.of(champ, champ), signature, Optional.empty()),
                () -> new Formulaire.Identite(new FormulaireId(UUID.randomUUID()), LOCATAIRE, "HACCP"),
                () -> new Formulaire(identite, Map.of(), List.of()));
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("nullites")
    void doitRefuserUneDonneeAbsente(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> nullites() {
        Signature signature = new Signature(FormulaireFabrique.AUTEURE, FormulaireFabrique.LE);
        Optional<Integer> vide = Optional.empty();
        return Stream.of(
                () -> new FormulaireId(null), () -> new Signature(null, FormulaireFabrique.LE), () -> new Signature(FormulaireFabrique.AUTEURE, null),
                () -> new ContraintesChamp(null, Optional.empty(), Optional.empty(), Optional.empty()),
                () -> new ContraintesChamp(vide, null, Optional.empty(), Optional.empty()),
                () -> new ContraintesChamp(vide, Optional.empty(), null, Optional.empty()),
                () -> new ContraintesChamp(vide, Optional.empty(), Optional.empty(), null),
                () -> new ChampFormulaire(null, Map.of(), TypeChamp.DATE, false, ContraintesChamp.AUCUNE),
                () -> new ChampFormulaire("a", Map.of(), null, false, ContraintesChamp.AUCUNE),
                () -> new ChampFormulaire("a", Map.of(), TypeChamp.DATE, false, null),
                () -> new VersionFormulaire(1, FormulaireFabrique.champs(), null, Optional.empty()),
                () -> new VersionFormulaire(1, FormulaireFabrique.champs(), signature, null),
                () -> new Formulaire.Identite(null, LOCATAIRE, "a"), () -> new Formulaire.Identite(new FormulaireId(UUID.randomUUID()), null, "a"),
                () -> new Formulaire.Identite(new FormulaireId(UUID.randomUUID()), LOCATAIRE, null),
                () -> new Formulaire(null, Map.of(), List.of()));
    }

    @Test
    void doitPorterDesCodesStablesEtReconnaitreLesTypes() {
        // Act
        List<String> codes = List.of(new FormulaireIntrouvable().code(), new CodeFormulaireDejaUtilise().code(), new AucunBrouillon().code(),
                new PublicationParAuteur().code());

        // Assert
        assertThat(codes).containsExactly("configuration.formulaire.introuvable", "configuration.formulaire.code-deja-utilise",
                "configuration.formulaire.aucun-brouillon", "configuration.formulaire.publication-par-auteur");
        assertThat(TypeChamp.parNom("LISTE")).contains(TypeChamp.LISTE);
        assertThat(TypeChamp.parNom("liste")).isEmpty();
    }
}
