package ca.vinaitsolution.vinafoodservice.referentiel.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.ListerTypesIdentifiantRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire.ListerTypesIdentifiantGestionnaire;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;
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

    @Test
    void doitListerSeulementLesTypesActifsSurDemande() {
        // Arrange
        ListerTypesIdentifiantGestionnaire liste = new ListerTypesIdentifiantGestionnaire(types);

        // Act
        List<TypeIdentifiantVue> actifs = liste.traiter(new ListerTypesIdentifiantRequete(locataire, true));

        // Assert
        assertThat(actifs).extracting(TypeIdentifiantVue::code).containsExactly("NAS", "EXOTIQUE");
    }
}
