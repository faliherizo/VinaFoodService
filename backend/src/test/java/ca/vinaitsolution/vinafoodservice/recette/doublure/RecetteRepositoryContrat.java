package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.MetsDejaExistant;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NomMets;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat du port d'écriture des recettes, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface RecetteRepositoryContrat {

    RecetteRepository recettes();

    private static Recette nouvelle(LocataireId locataire, String nom) {
        return RecetteFabrique.nouvelle(locataire, new RecetteId(UUID.randomUUID()), nom);
    }

    @Test
    default void doitRelireLaRecetteTelleQuAjoutee() {
        // Arrange
        Recette recette = nouvelle(new LocataireId(UUID.randomUUID()), "Crêpes");
        recettes().ajouter(recette);

        // Act
        Optional<Recette> relue = recettes().charger(recette.locataire(), recette.id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().isEqualTo(recette);
    }

    @Test
    default void doitRelireChaqueVersionApresBrouillonActivationEtNouvelleVersion() {
        // Arrange
        Recette recette = nouvelle(new LocataireId(UUID.randomUUID()), "Poulet à la crème");
        recettes().ajouter(recette);
        Recette rempli = recette.modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(0));
        recettes().mettreAJour(rempli, VersionAgregat.INITIALE);
        Recette active = rempli.activerBrouillon(RecetteFabrique.modification(1));
        recettes().mettreAJour(active, new VersionAgregat(1));
        Recette ouverte = active.ouvrirVersion(RecetteFabrique.modification(2));
        recettes().mettreAJour(ouverte, new VersionAgregat(2));
        Recette remplacee = ouverte.modifierBrouillon(ContenuVersion.initial(new Portions(4)), RecetteFabrique.modification(3))
                .modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(4))
                .activerBrouillon(RecetteFabrique.modification(5));

        // Act
        recettes().mettreAJour(remplacee, new VersionAgregat(3));

        // Assert
        assertThat(recettes().charger(recette.locataire(), recette.id())).get().usingRecursiveComparison().isEqualTo(remplacee);
    }

    @Test
    default void doitRelireUneRecetteAjouteeAvecSonHistorique() {
        // Arrange
        Recette historique = RecetteFabrique.active("Poulet").ouvrirVersion(RecetteFabrique.modification(2))
                .activerBrouillon(RecetteFabrique.modification(3));
        Recette recette = new Recette(new Recette.Identite(new RecetteId(UUID.randomUUID()), new LocataireId(UUID.randomUUID())),
                historique.fiche(), historique.versions(), historique.revision());

        // Act
        recettes().ajouter(recette);

        // Assert
        assertThat(recettes().charger(recette.locataire(), recette.id())).get().usingRecursiveComparison().isEqualTo(recette);
    }

    @Test
    default void doitRemplacerLesLignesDuBrouillonParUneListePlusCourte() {
        // Arrange
        Recette recette = nouvelle(new LocataireId(UUID.randomUUID()), "Crêpes");
        recettes().ajouter(recette);
        Recette rempli = recette.modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(0));
        recettes().mettreAJour(rempli, VersionAgregat.INITIALE);
        Recette videe = rempli.modifierBrouillon(ContenuVersion.initial(new Portions(8)), RecetteFabrique.modification(1));

        // Act
        recettes().mettreAJour(videe, new VersionAgregat(1));

        // Assert
        assertThat(recettes().charger(recette.locataire(), recette.id())).get().usingRecursiveComparison().isEqualTo(videe);
    }

    @Test
    default void doitRelireLesSubstitutsDUnGabaritDansLeurOrdre() {
        // Arrange
        Recette recette = nouvelle(new LocataireId(UUID.randomUUID()), "Sauté de protéines");
        recettes().ajouter(recette);
        Recette gabarit = recette.modifierBrouillon(RecetteFabrique.gabarit(), RecetteFabrique.modification(0));

        // Act
        recettes().mettreAJour(gabarit, VersionAgregat.INITIALE);

        // Assert
        assertThat(recettes().charger(recette.locataire(), recette.id())).get().usingRecursiveComparison().isEqualTo(gabarit);
    }

    @Test
    default void doitRetirerLesSubstitutsAvecLaComposanteOuLaLigneQuiLesPortait() {
        // Arrange
        Recette recette = nouvelle(new LocataireId(UUID.randomUUID()), "Sauté de protéines");
        recettes().ajouter(recette);
        Recette gabarit = recette.modifierBrouillon(RecetteFabrique.gabarit(), RecetteFabrique.modification(0));
        recettes().mettreAJour(gabarit, VersionAgregat.INITIALE);
        Recette fixe = gabarit.modifierBrouillon(RecetteFabrique.sansLait(), RecetteFabrique.modification(1));

        // Act
        recettes().mettreAJour(fixe, new VersionAgregat(1));

        // Assert
        assertThat(recettes().charger(recette.locataire(), recette.id())).get().usingRecursiveComparison().isEqualTo(fixe);
    }

    @Test
    default void doitActiverUnGabaritEtGarderSesSubstituts() {
        // Arrange
        Recette recette = nouvelle(new LocataireId(UUID.randomUUID()), "Sauté de protéines");
        recettes().ajouter(recette);
        Recette gabarit = recette.modifierBrouillon(RecetteFabrique.gabarit(), RecetteFabrique.modification(0));
        recettes().mettreAJour(gabarit, VersionAgregat.INITIALE);
        Recette active = gabarit.activerBrouillon(RecetteFabrique.modification(1)).ouvrirVersion(RecetteFabrique.modification(2));

        // Act
        recettes().mettreAJour(active, new VersionAgregat(1));

        // Assert
        assertThat(recettes().charger(recette.locataire(), recette.id())).get().usingRecursiveComparison().isEqualTo(active);
    }

    @Test
    default void doitRefuserUneMiseAJourSurUneVersionDepassee() {
        // Arrange
        Recette recette = nouvelle(new LocataireId(UUID.randomUUID()), "Crêpes");
        recettes().ajouter(recette);
        recettes().mettreAJour(recette.modifierBrouillon(RecetteFabrique.complet(), RecetteFabrique.modification(0)),
                VersionAgregat.INITIALE);
        Recette concurrente = recette.modifierFiche(recette.fiche(), RecetteFabrique.modification(0));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> recettes().mettreAJour(concurrente, VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserDeMettreAJourUneRecetteInconnue() {
        // Arrange
        Recette inconnue = nouvelle(new LocataireId(UUID.randomUUID()), "Crêpes");

        // Act & Assert
        assertThatExceptionOfType(RecetteIntrouvable.class)
                .isThrownBy(() -> recettes().mettreAJour(inconnue, VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserDeRenommerVersUnMetsDejaPrisSansEgardALaCasse() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        recettes().ajouter(nouvelle(locataire, "Pâté chinois"));
        Recette autre = nouvelle(locataire, "Pouding");
        recettes().ajouter(autre);
        Recette renommee = autre.modifierFiche(new Recette.Fiche(new NomMets("PÂTÉ  chinois"), RecetteFabrique.CASSEROLE),
                RecetteFabrique.modification(0));

        // Act & Assert
        assertThatExceptionOfType(MetsDejaExistant.class).isThrownBy(() -> recettes().mettreAJour(renommee, VersionAgregat.INITIALE));
    }

    @Test
    default void doitRefuserDAjouterUnMetsDejaPrisDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        recettes().ajouter(nouvelle(locataire, "Pâté chinois"));
        Recette doublon = nouvelle(locataire, " pâté   CHINOIS");

        // Act & Assert
        assertThatExceptionOfType(MetsDejaExistant.class).isThrownBy(() -> recettes().ajouter(doublon));
    }

    @Test
    default void doitAdmettreLeMemeMetsDansUnAutreTenantEtIsolerLaLecture() {
        // Arrange
        Recette recette = nouvelle(new LocataireId(UUID.randomUUID()), "Pâté chinois");
        recettes().ajouter(recette);
        LocataireId autre = new LocataireId(UUID.randomUUID());
        recettes().ajouter(nouvelle(autre, "Pâté chinois"));

        // Act
        Optional<Recette> lue = recettes().charger(autre, recette.id());

        // Assert
        assertThat(lue).isEmpty();
    }
}
