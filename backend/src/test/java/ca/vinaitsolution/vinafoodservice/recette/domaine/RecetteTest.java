package ca.vinaitsolution.vinafoodservice.recette.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.VersionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.AucuneVersionActive;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.BrouillonAbsent;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.BrouillonDejaOuvert;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.PlafondVersionsAtteint;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.VersionIncomplete;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.JalonsVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NomMets;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.doublure.RecetteFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.Assertions.tuple;

/** Agrégat recette (EF-01, ADR 0113) : une version active au plus, un brouillon au plus, versions immuables. */
class RecetteTest {

    private static final ContenuVersion INITIAL = ContenuVersion.initial(new Portions(10));

    @Test
    void doitNaitreAvecUnPremierBrouillonALaVersionDAgregatInitiale() {
        // Act
        Recette recette = RecetteFabrique.nouvelle("Crêpes");

        // Assert
        assertThat(recette.versions()).extracting(VersionRecette::numero, VersionRecette::etat)
                .containsExactly(tuple(1, EtatVersion.BROUILLON));
        assertThat(recette.revision().version()).isEqualTo(VersionAgregat.INITIALE);
        assertThat(recette.etat()).isEqualTo(EtatRecette.BROUILLON);
        assertThat(recette.brouillon()).map(VersionRecette::contenu).contains(INITIAL);
        assertThat(recette.versionActive()).isEmpty();
        assertThat(recette.id()).isEqualTo(recette.identite().id());
        assertThat(recette.locataire()).isEqualTo(RecetteFabrique.locataire());
    }

    @Test
    void doitModifierLaFicheSurLaVersionLue() {
        // Arrange
        Recette recette = RecetteFabrique.nouvelle("Crêpes");

        // Act
        Recette modifiee = recette.modifierFiche(new Recette.Fiche(new NomMets("Crêpes fines"), RecetteFabrique.VEGETARIEN),
                RecetteFabrique.modification(0));

        // Assert
        assertThat(modifiee.fiche().nom().valeur()).isEqualTo("Crêpes fines");
        assertThat(modifiee.fiche().typePlat()).isEqualTo(RecetteFabrique.VEGETARIEN);
        assertThat(modifiee.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(modifiee.revision().auteur()).contains(RecetteFabrique.AUTEUR);
    }

    @Test
    void doitRefuserUneModificationSurUneVersionDepassee() {
        // Arrange
        Recette recette = RecetteFabrique.nouvelle("Crêpes");

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> recette.modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(3)));
    }

    @Test
    void doitRemplacerLeContenuDuBrouillonSansToucherAuxAutresVersions() {
        // Arrange
        Recette recette = RecetteFabrique.active("Poulet").ouvrirVersion(RecetteFabrique.modification(2));

        // Act
        Recette modifiee = recette.modifierBrouillon(INITIAL, RecetteFabrique.modification(3));

        // Assert
        assertThat(modifiee.version(1)).map(VersionRecette::contenu).contains(RecetteFabrique.complet());
        assertThat(modifiee.version(2)).map(VersionRecette::contenu).contains(INITIAL);
        assertThat(modifiee.etat()).isEqualTo(EtatRecette.PROPOSEE);
    }

    @Test
    void doitActiverLeBrouillonComplet() {
        // Arrange
        Recette recette = RecetteFabrique.nouvelle("Poulet").modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(0));

        // Act
        Recette activee = recette.activerBrouillon(RecetteFabrique.modification(1));

        // Assert
        assertThat(activee.versionActive()).map(VersionRecette::numero).contains(1);
        assertThat(activee.versionActive()).map(VersionRecette::jalons).map(JalonsVersion::activeeLe)
                .contains(Optional.of(RecetteFabrique.modification(1).le()));
        assertThat(activee.brouillon()).isEmpty();
        assertThat(activee.etat()).isEqualTo(EtatRecette.ACTIVE);
    }

    @Test
    void doitRemplacerLAncienneVersionActiveAuMemeInstant() {
        // Arrange
        Recette recette = RecetteFabrique.active("Poulet").ouvrirVersion(RecetteFabrique.modification(2));

        // Act
        Recette activee = recette.activerBrouillon(RecetteFabrique.modification(3));

        // Assert
        assertThat(activee.version(1)).map(VersionRecette::etat).contains(EtatVersion.REMPLACEE);
        assertThat(activee.version(1)).map(version -> version.jalons().remplaceeLe())
                .contains(Optional.of(RecetteFabrique.modification(3).le()));
        assertThat(activee.version(2)).map(VersionRecette::etat).contains(EtatVersion.ACTIVE);
    }

    @Test
    void doitRefuserDActiverUnBrouillonIncomplet() {
        // Arrange
        Recette recette = RecetteFabrique.nouvelle("Crêpes");

        // Act & Assert
        assertThatExceptionOfType(VersionIncomplete.class).isThrownBy(() -> recette.activerBrouillon(RecetteFabrique.modification(0)));
    }

    @Test
    void doitRefuserDActiverSansBrouillon() {
        // Arrange
        Recette recette = RecetteFabrique.active("Poulet");

        // Act & Assert
        assertThatExceptionOfType(BrouillonAbsent.class).isThrownBy(() -> recette.activerBrouillon(RecetteFabrique.modification(2)));
    }

    @Test
    void doitRefuserDeModifierSansBrouillon() {
        // Arrange
        Recette recette = RecetteFabrique.active("Poulet");

        // Act & Assert
        assertThatExceptionOfType(BrouillonAbsent.class)
                .isThrownBy(() -> recette.modifierBrouillon(INITIAL, RecetteFabrique.modification(2)));
    }

    @Test
    void doitOuvrirLaVersionSuivanteCopieDeLActive() {
        // Arrange
        Recette recette = RecetteFabrique.active("Poulet");

        // Act
        Recette ouverte = recette.ouvrirVersion(RecetteFabrique.modification(2));

        // Assert
        assertThat(ouverte.brouillon()).map(VersionRecette::numero).contains(2);
        assertThat(ouverte.brouillon()).map(VersionRecette::contenu).contains(RecetteFabrique.complet());
        assertThat(ouverte.brouillon()).map(version -> version.jalons().creeeLe()).contains(RecetteFabrique.modification(2).le());
    }

    @Test
    void doitRefuserUnSecondBrouillonOuUneVersionSansActive() {
        // Arrange
        Recette recette = RecetteFabrique.nouvelle("Crêpes");

        // Act & Assert
        assertThatExceptionOfType(BrouillonDejaOuvert.class).isThrownBy(() -> recette.ouvrirVersion(RecetteFabrique.modification(0)));
    }

    @Test
    void doitRefuserDOuvrirUneVersionSansVersionActive() {
        // Arrange
        VersionRecette remplacee = new VersionRecette(1, EtatVersion.REMPLACEE, INITIAL, JalonsVersion.creeeLe(RecetteFabrique.INSTANT));
        Recette recette = new Recette(RecetteFabrique.nouvelle("Crêpes").identite(), RecetteFabrique.nouvelle("Crêpes").fiche(),
                List.of(remplacee), Revision.initiale(RecetteFabrique.AUTEUR, RecetteFabrique.INSTANT));

        // Act & Assert
        assertThatExceptionOfType(AucuneVersionActive.class).isThrownBy(() -> recette.ouvrirVersion(RecetteFabrique.modification(0)));
    }

    @Test
    void doitPlafonnerLeNombreDeVersions() {
        // Arrange
        List<VersionRecette> versions = IntStream.rangeClosed(1, Recette.VERSIONS_MAX).mapToObj(numero -> new VersionRecette(numero,
                numero == Recette.VERSIONS_MAX ? EtatVersion.ACTIVE : EtatVersion.REMPLACEE, INITIAL,
                JalonsVersion.creeeLe(RecetteFabrique.INSTANT))).toList();
        Recette recette = new Recette(RecetteFabrique.nouvelle("Crêpes").identite(), RecetteFabrique.nouvelle("Crêpes").fiche(), versions,
                Revision.initiale(RecetteFabrique.AUTEUR, RecetteFabrique.INSTANT));

        // Act & Assert
        assertThatExceptionOfType(PlafondVersionsAtteint.class).isThrownBy(() -> recette.ouvrirVersion(RecetteFabrique.modification(0)));
    }

    static Stream<List<VersionRecette>> versionsInvalides() {
        return Stream.of(List.of(), List.of(version(1, EtatVersion.BROUILLON), version(2, EtatVersion.BROUILLON)),
                List.of(version(1, EtatVersion.ACTIVE), version(2, EtatVersion.ACTIVE)));
    }

    @ParameterizedTest
    @MethodSource("versionsInvalides")
    void doitRefuserAucuneVersionDeuxActivesOuDeuxBrouillons(List<VersionRecette> versions) {
        // Arrange
        Recette modele = RecetteFabrique.nouvelle("Crêpes");

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Recette(modele.identite(), modele.fiche(), versions,
                modele.revision()));
    }

    @Test
    void doitTrierLesVersionsParNumero() {
        // Arrange
        Recette modele = RecetteFabrique.nouvelle("Crêpes");

        // Act
        Recette recette = new Recette(modele.identite(), modele.fiche(), List.of(version(2, EtatVersion.BROUILLON),
                version(1, EtatVersion.ACTIVE)), modele.revision());

        // Assert
        assertThat(recette.versions()).extracting(VersionRecette::numero).containsExactly(1, 2);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, Recette.VERSIONS_MAX + 1})
    void doitBornerLeNumeroDeVersion(int numero) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> version(numero, EtatVersion.BROUILLON));
    }

    @Test
    void doitExigerLeNomDuMetsDeLaFiche() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Recette.Fiche(null, RecetteFabrique.CASSEROLE));
    }

    @Test
    void doitExigerLIdentifiantDeLaRecette() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Recette.Identite(null, RecetteFabrique.locataire()));
    }

    private static VersionRecette version(int numero, EtatVersion etat) {
        return new VersionRecette(numero, etat, INITIAL, JalonsVersion.creeeLe(RecetteFabrique.INSTANT));
    }
}
