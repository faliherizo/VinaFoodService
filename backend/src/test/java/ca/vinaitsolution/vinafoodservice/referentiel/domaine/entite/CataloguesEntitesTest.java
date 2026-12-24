package ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CorrespondanceRemplacee;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.DateEffetInvalide;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.ValeurRetiree;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.PeriodeEffet;
import ca.vinaitsolution.vinafoodservice.referentiel.doublure.CatalogueFabrique;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Invariants des valeurs et des correspondances (MT-04, règles 2 à 6). */
class CataloguesEntitesTest {

    private static final LocalDate RETRAIT = LocalDate.parse("2026-01-01");
    private static final ErreurChamp CIBLE_INVALIDE = new ErreurChamp("valeurId", ValeurCatalogue.CIBLE_INVALIDE);

    private final Catalogue allergenes = CatalogueFabrique.catalogue(new LocataireId(UUID.randomUUID()), "allergene");
    private final ValeurCatalogue sesame = CatalogueFabrique.valeur(allergenes, "SESAME");
    private final Correspondance.Origine sesameFournisseur = CatalogueFabrique.origine("FOURN-A", "SES-1");

    @Test
    void doitAjouterUneValeurEnVigueurAuCatalogueDuTenant() {
        // Act
        ValeurCatalogue valeur = CatalogueFabrique.valeur(allergenes, "GLUTEN");

        // Assert
        assertThat(valeur.locataire()).isEqualTo(allergenes.locataire());
        assertThat(valeur.appartientA(allergenes.id())).isTrue();
        assertThat(valeur.periode()).isEqualTo(PeriodeEffet.ouverteLe(CatalogueFabrique.DEBUT));
    }

    @Test
    void doitModifierLaPresentationSansToucherAuCode() {
        // Act
        sesame.modifier(CatalogueFabrique.presentation("Graines de sésame", 3));

        // Assert
        assertThat(sesame.presentation()).isEqualTo(CatalogueFabrique.presentation("Graines de sésame", 3));
        assertThat(sesame.identite().code().valeur()).isEqualTo("SESAME");
    }

    @Test
    void doitRetirerUneValeurALaDateDonnee() {
        // Act
        sesame.retirer(RETRAIT);

        // Assert
        assertThat(sesame.periode().effetAu()).contains(RETRAIT);
    }

    @Test
    void doitRefuserDeRetirerDeuxFois() {
        // Arrange
        sesame.retirer(RETRAIT);

        // Act & Assert
        assertThatExceptionOfType(ValeurRetiree.class).isThrownBy(() -> sesame.retirer(RETRAIT.plusDays(1)))
                .extracting(ValeurRetiree::code).isEqualTo("referentiel.valeur.retiree");
    }

    @Test
    void doitRefuserUnRetraitAvantLEntreeEnVigueur() {
        // Act & Assert
        assertThatExceptionOfType(DateEffetInvalide.class)
                .isThrownBy(() -> sesame.retirer(CatalogueFabrique.DEBUT.minusDays(1)));
    }

    @Test
    void doitCorrespondreAUneValeurEnVigueurDuMemeCatalogue() {
        // Act
        Correspondance correspondance = sesame.correspondre(new CorrespondanceId(UUID.randomUUID()), allergenes.id(), sesameFournisseur,
                RETRAIT);

        // Assert
        assertThat(correspondance.cible()).isEqualTo(sesame.id());
        assertThat(correspondance.locataire()).isEqualTo(sesame.locataire());
        assertThat(correspondance.appartientA(allergenes.id())).isTrue();
        assertThat(correspondance.origine()).isEqualTo(sesameFournisseur);
        assertThat(correspondance.periode()).isEqualTo(PeriodeEffet.ouverteLe(RETRAIT));
    }

    @Test
    void doitRefuserPourCibleUneValeurDUnAutreCatalogue() {
        // Arrange
        Catalogue preparations = CatalogueFabrique.catalogue(allergenes.locataire(), "type-preparation");
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> sesame.correspondre(id, preparations.id(), sesameFournisseur, RETRAIT))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(CIBLE_INVALIDE);
    }

    @Test
    void doitRefuserPourCibleUneValeurRetiree() {
        // Arrange
        sesame.retirer(RETRAIT);
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> sesame.correspondre(id, allergenes.id(), sesameFournisseur, RETRAIT))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(CIBLE_INVALIDE);
    }

    @Test
    void doitFermerLAncienneEtOuvrirLaRemplacanteLeMemeJour() {
        // Arrange
        Correspondance ancienne = CatalogueFabrique.correspondance(sesame, sesameFournisseur);
        ValeurCatalogue soja = CatalogueFabrique.valeur(allergenes, "SOJA");

        // Act
        Correspondance remplacante = ancienne.remplacerPar(soja, new CorrespondanceId(UUID.randomUUID()),
                RETRAIT);

        // Assert
        assertThat(ancienne.periode().effetAu()).contains(RETRAIT);
        assertThat(remplacante.cible()).isEqualTo(soja.id());
        assertThat(remplacante.origine()).isEqualTo(sesameFournisseur);
        assertThat(remplacante.periode()).isEqualTo(PeriodeEffet.ouverteLe(RETRAIT));
    }

    @Test
    void doitRefuserDeRemplacerUneCorrespondanceFermee() {
        // Arrange
        Correspondance ancienne = CatalogueFabrique.correspondance(sesame, sesameFournisseur);
        ancienne.remplacerPar(sesame, new CorrespondanceId(UUID.randomUUID()), RETRAIT);
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceRemplacee.class)
                .isThrownBy(() -> ancienne.remplacerPar(sesame, id, RETRAIT.plusDays(1)));
    }

    @Test
    void doitRefuserUnRemplacementAvantLEntreeEnVigueur() {
        // Arrange
        Correspondance ancienne = CatalogueFabrique.correspondance(sesame, sesameFournisseur);
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(DateEffetInvalide.class)
                .isThrownBy(() -> ancienne.remplacerPar(sesame, id, CatalogueFabrique.DEBUT.minusDays(1)));
    }

    @Test
    void doitLaisserOuverteLaCorrespondanceSiLaNouvelleCibleEstRefusee() {
        // Arrange
        Correspondance ancienne = CatalogueFabrique.correspondance(sesame, sesameFournisseur);
        ValeurCatalogue retiree = CatalogueFabrique.valeur(allergenes, "GLUTEN");
        retiree.retirer(CatalogueFabrique.DEBUT);
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ancienne.remplacerPar(retiree, id, RETRAIT));
    }

    @Test
    void doitRestaurerUneCorrespondanceAvecSonIdentite() {
        // Arrange
        Correspondance correspondance = CatalogueFabrique.correspondance(sesame, sesameFournisseur);

        // Act
        Correspondance relue = new Correspondance(correspondance.identite(), correspondance.origine(),
                correspondance.cible(), new PeriodeEffet(CatalogueFabrique.DEBUT, Optional.empty()));

        // Assert
        assertThat(relue.id()).isEqualTo(correspondance.id());
        assertThat(relue.appartientA(new ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId(UUID.randomUUID())))
                .isFalse();
    }
}
