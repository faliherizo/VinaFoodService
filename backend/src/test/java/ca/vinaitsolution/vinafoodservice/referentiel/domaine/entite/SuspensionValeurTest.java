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

    private final Catalogue preparations = CatalogueFabrique.catalogue(new LocataireId(UUID.randomUUID()), "type-preparation");
    private final ValeurCatalogue cru = CatalogueFabrique.valeur(preparations, "CRU");

    @Test
    void doitProposerUneValeurAjoutee() {
        // Act
        Disponibilite disponibilite = cru.disponibilite();

        // Assert
        assertThat(disponibilite).isEqualTo(Disponibilite.PROPOSEE);
        assertThat(cru.estSuspendue()).isFalse();
    }

    @Test
    void doitSuspendreUneValeurProposeeSansToucherASaPeriode() {
        // Act
        cru.suspendre();

        // Assert
        assertThat(cru.estSuspendue()).isTrue();
        assertThat(cru.disponibilite()).isEqualTo(Disponibilite.SUSPENDUE);
        assertThat(cru.periode().estClose()).isFalse();
    }

    @Test
    void doitRefuserDeSuspendreUneValeurDejaSuspendue() {
        // Arrange
        cru.suspendre();

        // Act & Assert
        assertThatExceptionOfType(ValeurDejaSuspendue.class).isThrownBy(cru::suspendre)
                .extracting(ValeurDejaSuspendue::code).isEqualTo("referentiel.valeur.deja-suspendue");
    }

    @Test
    void doitRefuserDeSuspendreUneValeurRetiree() {
        // Arrange
        cru.retirer(RETRAIT);

        // Act & Assert
        assertThatExceptionOfType(ValeurRetiree.class).isThrownBy(cru::suspendre);
    }

    @Test
    void doitReactiverUneValeurSuspendue() {
        // Arrange
        cru.suspendre();

        // Act
        cru.reactiver();

        // Assert
        assertThat(cru.estSuspendue()).isFalse();
        assertThat(cru.disponibilite()).isEqualTo(Disponibilite.PROPOSEE);
    }

    @Test
    void doitRefuserDeReactiverUneValeurProposee() {
        // Act & Assert
        assertThatExceptionOfType(ValeurNonSuspendue.class).isThrownBy(cru::reactiver)
                .extracting(ValeurNonSuspendue::code).isEqualTo("referentiel.valeur.non-suspendue");
    }

    @Test
    void doitRefuserDeReactiverUneValeurSuspenduePuisRetiree() {
        // Arrange
        cru.suspendre();
        cru.retirer(RETRAIT);

        // Act & Assert
        assertThatExceptionOfType(ValeurRetiree.class).isThrownBy(cru::reactiver);
    }

    @Test
    void doitRefuserPourCibleDeCorrespondanceUneValeurSuspendue() {
        // Arrange
        cru.suspendre();
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());
        Correspondance.Origine origine = CatalogueFabrique.origine("FOURN-A", "CRU-1");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> cru.correspondre(id, preparations.id(), origine, RETRAIT))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("valeurId", ValeurCatalogue.CIBLE_INVALIDE));
    }

    @Test
    void doitExigerUneDisponibilite() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ValeurCatalogue(cru.identite(), cru.presentation(),
                cru.periode(), null)).withMessage("disponibilite");
    }

    @Test
    void doitRenommerUnCatalogueSansChangerSonCodeNiSonIdentifiant() {
        // Act
        Catalogue renomme = preparations.renommer(CatalogueFabrique.libelles("Préparations des denrées"),
                CatalogueFabrique.modificationSur(preparations));

        // Assert
        assertThat(renomme.libelles()).isEqualTo(CatalogueFabrique.libelles("Préparations des denrées"));
        assertThat(renomme.code()).isEqualTo(preparations.code());
        assertThat(renomme.id()).isEqualTo(preparations.id());
        assertThat(renomme.locataire()).isEqualTo(preparations.locataire());
        assertThat(renomme.revision().version().numero()).isEqualTo(1);
        assertThat(renomme.revision().auteur()).contains(CatalogueFabrique.MODIFICATEUR);
    }

    @Test
    void doitRefuserDeRenommerUnCatalogueSurUneVersionDepassee() {
        // Arrange
        Catalogue renomme = preparations.renommer(CatalogueFabrique.libelles("Préparations"),
                CatalogueFabrique.modificationSur(preparations));
        Modification surVersionDepassee = CatalogueFabrique.modificationSur(preparations);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class)
                .isThrownBy(() -> renomme.renommer(CatalogueFabrique.libelles("Autre"), surVersionDepassee))
                .extracting(ModificationConcurrente::sujetAuteur).isEqualTo(Optional.of(CatalogueFabrique.MODIFICATEUR.sujet()));
    }

    @Test
    void doitExigerUneRevision() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new Catalogue(preparations.id(), preparations.locataire(),
                preparations.code(), preparations.libelles(), null)).withMessage("revision");
    }
}
