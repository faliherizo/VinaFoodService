package ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurDejaSuspendue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurNonSuspendue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurRetiree;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.Disponibilite;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.CatalogueFabrique;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Suspension et réactivation d'une valeur, libellés d'un catalogue (MT-04 bis, règles 1 à 3 et 6). */
class SuspensionValeurTest {

    private static final LocalDate RETRAIT = LocalDate.parse("2026-01-01");

    private final Catalogue precautions = CatalogueFabrique.catalogue(new LocataireId(UUID.randomUUID()), "type-precaution");
    private final ValeurCatalogue contact = CatalogueFabrique.valeur(precautions, "CONTACT");

    @Test
    void doitProposerUneValeurAjoutee() {
        // Act
        Disponibilite disponibilite = contact.disponibilite();

        // Assert
        assertThat(disponibilite).isEqualTo(Disponibilite.PROPOSEE);
        assertThat(contact.estSuspendue()).isFalse();
    }

    @Test
    void doitSuspendreUneValeurProposeeSansToucherASaPeriode() {
        // Act
        contact.suspendre();

        // Assert
        assertThat(contact.estSuspendue()).isTrue();
        assertThat(contact.disponibilite()).isEqualTo(Disponibilite.SUSPENDUE);
        assertThat(contact.periode().estClose()).isFalse();
    }

    @Test
    void doitRefuserDeSuspendreUneValeurDejaSuspendue() {
        // Arrange
        contact.suspendre();

        // Act & Assert
        assertThatExceptionOfType(ValeurDejaSuspendue.class).isThrownBy(contact::suspendre)
                .extracting(ValeurDejaSuspendue::code).isEqualTo("referentiel.valeur.deja-suspendue");
    }

    @Test
    void doitRefuserDeSuspendreUneValeurRetiree() {
        // Arrange
        contact.retirer(RETRAIT);

        // Act & Assert
        assertThatExceptionOfType(ValeurRetiree.class).isThrownBy(contact::suspendre);
    }

    @Test
    void doitReactiverUneValeurSuspendue() {
        // Arrange
        contact.suspendre();

        // Act
        contact.reactiver();

        // Assert
        assertThat(contact.estSuspendue()).isFalse();
        assertThat(contact.disponibilite()).isEqualTo(Disponibilite.PROPOSEE);
    }

    @Test
    void doitRefuserDeReactiverUneValeurProposee() {
        // Act & Assert
        assertThatExceptionOfType(ValeurNonSuspendue.class).isThrownBy(contact::reactiver)
                .extracting(ValeurNonSuspendue::code).isEqualTo("referentiel.valeur.non-suspendue");
    }

    @Test
    void doitRefuserDeReactiverUneValeurSuspenduePuisRetiree() {
        // Arrange
        contact.suspendre();
        contact.retirer(RETRAIT);

        // Act & Assert
        assertThatExceptionOfType(ValeurRetiree.class).isThrownBy(contact::reactiver);
    }

    @Test
    void doitRefuserPourCibleDeCorrespondanceUneValeurSuspendue() {
        // Arrange
        contact.suspendre();
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());
        Correspondance.Origine origine = CatalogueFabrique.origine("SIL-P", "CONT");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> contact.correspondre(id, precautions.id(), origine, RETRAIT))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("valeurId", ValeurCatalogue.CIBLE_INVALIDE));
    }

    @Test
    void doitExigerUneDisponibilite() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ValeurCatalogue(contact.identite(), contact.presentation(),
                contact.periode(), null)).withMessage("disponibilite");
    }

    @Test
    void doitRenommerUnCatalogueSansChangerSonCodeNiSonIdentifiant() {
        // Act
        Catalogue renomme = precautions.renommer(CatalogueFabrique.libelles("Précautions additionnelles"),
                CatalogueFabrique.modificationSur(precautions));

        // Assert
        assertThat(renomme.libelles()).isEqualTo(CatalogueFabrique.libelles("Précautions additionnelles"));
        assertThat(renomme.code()).isEqualTo(precautions.code());
        assertThat(renomme.id()).isEqualTo(precautions.id());
        assertThat(renomme.locataire()).isEqualTo(precautions.locataire());
        assertThat(renomme.revision().version().numero()).isEqualTo(1);
        assertThat(renomme.revision().auteur()).contains(CatalogueFabrique.MODIFICATEUR);
    }

    @Test
    void doitRefuserDeRenommerUnCatalogueSurUneVersionDepassee() {
        // Arrange
        Catalogue renomme = precautions.renommer(CatalogueFabrique.libelles("Précautions"),
                CatalogueFabrique.modificationSur(precautions));
        Modification surVersionDepassee = CatalogueFabrique.modificationSur(precautions);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> renomme.renommer(CatalogueFabrique.libelles("Autre"), surVersionDepassee))
                .extracting(ModificationConcurrente::sujetAuteur).isEqualTo(Optional.of(CatalogueFabrique.MODIFICATEUR.sujet()));
    }

    @Test
    void doitExigerUneRevision() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Catalogue(precautions.id(), precautions.locataire(),
                precautions.code(), precautions.libelles(), null)).withMessage("revision");
    }
}
