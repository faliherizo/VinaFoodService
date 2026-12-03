package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.CodeFormulaireDejaUtilise;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.FormulaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.FormulaireRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.Signature;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat du dépôt des formulaires, exécuté contre la doublure et contre Spring Data JPA (LSP, ADR 0009). */
public interface FormulaireRepositoryContrat {

    FormulaireRepository formulaires();

    @Test
    default void doitRelireUnFormulaireEtSesVersionsDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Formulaire formulaire = FormulaireFabrique.publie(locataire, "iso");
        formulaires().ajouter(formulaire);
        formulaire.rediger(FormulaireFabrique.champs().subList(0, 2), new Signature(FormulaireFabrique.AUTEURE, FormulaireFabrique.LE));

        // Act
        formulaires().mettreAJour(formulaire);

        // Assert
        assertThat(formulaires().charger(locataire, formulaire.id())).get().usingRecursiveComparison().isEqualTo(formulaire);
        assertThat(formulaires().charger(new LocataireId(UUID.randomUUID()), formulaire.id())).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        formulaires().ajouter(FormulaireFabrique.formulaire(locataire, "doublon"));
        formulaires().ajouter(FormulaireFabrique.formulaire(new LocataireId(UUID.randomUUID()), "doublon"));

        // Act & Assert
        assertThatExceptionOfType(CodeFormulaireDejaUtilise.class).isThrownBy(() -> formulaires().ajouter(
                FormulaireFabrique.formulaire(locataire, "doublon")));
    }

    @Test
    default void doitRefuserDeMettreAJourUnFormulaireInconnu() {
        // Act & Assert
        assertThatExceptionOfType(FormulaireIntrouvable.class).isThrownBy(() -> formulaires().mettreAJour(
                FormulaireFabrique.formulaire(new LocataireId(UUID.randomUUID()), "absent")));
    }

    @Test
    default void doitListerLesFormulairesDuTenantParCode() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        formulaires().ajouter(FormulaireFabrique.formulaire(locataire, "zeta"));
        formulaires().ajouter(FormulaireFabrique.formulaire(locataire, "alpha"));

        // Act
        List<Formulaire> liste = formulaires().lister(locataire);

        // Assert
        assertThat(liste).extracting(formulaire -> formulaire.identite().code()).containsExactly("alpha", "zeta");
    }
}
