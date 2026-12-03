package ca.vinaitsolution.vinafoodservice.referentiel.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.ListerTypesIdentifiantRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.VerifierIdentifiantRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ListerTypesIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.VerifierIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.IdentifiantVerifieVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.politique.PolitiquesValidationIdentifiant;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.TypeIdentifiantLectureMemoire;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.TypesIdentifiantFabrique;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class LecturesTypeIdentifiantTest {

    private final LocataireId locataire = TypesIdentifiantFabrique.nouveauLocataire();
    private final TypeIdentifiantLectureMemoire types = new TypeIdentifiantLectureMemoire(locataire)
            .avec(TypeIdentifiantLectureMemoire.vue("NAS", "LUHN", Optional.empty(), true))
            .avec(TypeIdentifiantLectureMemoire.vue("ANCIEN", "AUCUNE", Optional.empty(), false))
            .avec(TypeIdentifiantLectureMemoire.vue("EXOTIQUE", "RETIRE", Optional.empty(), true));
    private final VerifierIdentifiantGestionnaire verification = new VerifierIdentifiantGestionnaire(types,
            PolitiquesValidationIdentifiant.disponibles());

    @Test
    void doitListerSeulementLesTypesActifsSurDemande() {
        // Arrange
        ListerTypesIdentifiantGestionnaire liste = new ListerTypesIdentifiantGestionnaire(types);

        // Act
        List<TypeIdentifiantVue> actifs = liste.traiter(new ListerTypesIdentifiantRequete(locataire, true));

        // Assert
        assertThat(actifs).extracting(TypeIdentifiantVue::code).containsExactly("NAS", "EXOTIQUE");
    }

    @Test
    void doitValiderEtNormaliserUneValeurConforme() {
        // Act
        Optional<IdentifiantVerifieVue> verifie = verification.traiter(new VerifierIdentifiantRequete(locataire, "NAS",
                "046 454 286"));

        // Assert
        assertThat(verifie).get().extracting(IdentifiantVerifieVue::estValide, IdentifiantVerifieVue::valeurNormalisee)
                .containsExactly(true, "046454286");
    }

    @Test
    void doitJugerInvalideUneValeurNonConforme() {
        // Act
        Optional<IdentifiantVerifieVue> verifie = verification.traiter(new VerifierIdentifiantRequete(locataire, "NAS",
                "046 454 287"));

        // Assert
        assertThat(verifie).get().extracting(IdentifiantVerifieVue::estValide).isEqualTo(false);
    }

    @Test
    void doitJugerInvalideUneValeurVideSansExposerDeForme() {
        // Act
        Optional<IdentifiantVerifieVue> verifie = verification.traiter(new VerifierIdentifiantRequete(locataire, "NAS",
                " - "));

        // Assert
        assertThat(verifie).get().extracting(IdentifiantVerifieVue::estValide, IdentifiantVerifieVue::valeurNormalisee)
                .containsExactly(false, "");
    }

    @Test
    void doitJugerInvalideUneValeurDontLAlgorithmeNExistePlus() {
        // Act
        Optional<IdentifiantVerifieVue> verifie = verification.traiter(new VerifierIdentifiantRequete(locataire,
                "EXOTIQUE", "123"));

        // Assert
        assertThat(verifie).get().extracting(IdentifiantVerifieVue::estValide).isEqualTo(false);
    }

    @Test
    void doitIgnorerUnTypeInactif() {
        // Act
        Optional<IdentifiantVerifieVue> verifie = verification.traiter(new VerifierIdentifiantRequete(locataire,
                "ANCIEN", "123"));

        // Assert
        assertThat(verifie).isEmpty();
    }
}
