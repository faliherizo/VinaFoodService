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

    private final Catalogue pathogenes = CatalogueFabrique.catalogue(new LocataireId(UUID.randomUUID()), "pathogene");
    private final ValeurCatalogue sarm = CatalogueFabrique.valeur(pathogenes, "SARM");
    private final Correspondance.Origine mrsa = CatalogueFabrique.origine("SIL-P", "MRSA");

    @Test
    void doitAjouterUneValeurEnVigueurAuCatalogueDuTenant() {
        // Act
        ValeurCatalogue valeur = CatalogueFabrique.valeur(pathogenes, "ERV");

        // Assert
        assertThat(valeur.locataire()).isEqualTo(pathogenes.locataire());
        assertThat(valeur.appartientA(pathogenes.id())).isTrue();
        assertThat(valeur.periode()).isEqualTo(PeriodeEffet.ouverteLe(CatalogueFabrique.DEBUT));
    }

    @Test
    void doitModifierLaPresentationSansToucherAuCode() {
        // Act
        sarm.modifier(CatalogueFabrique.presentation("Staphylococcus aureus résistant", 3));

        // Assert
        assertThat(sarm.presentation()).isEqualTo(CatalogueFabrique.presentation("Staphylococcus aureus résistant", 3));
        assertThat(sarm.identite().code().valeur()).isEqualTo("SARM");
    }

    @Test
    void doitRetirerUneValeurALaDateDonnee() {
        // Act
        sarm.retirer(RETRAIT);

        // Assert
        assertThat(sarm.periode().effetAu()).contains(RETRAIT);
    }

    @Test
    void doitRefuserDeRetirerDeuxFois() {
        // Arrange
        sarm.retirer(RETRAIT);

        // Act & Assert
        assertThatExceptionOfType(ValeurRetiree.class).isThrownBy(() -> sarm.retirer(RETRAIT.plusDays(1)))
                .extracting(ValeurRetiree::code).isEqualTo("referentiel.valeur.retiree");
    }

    @Test
    void doitRefuserUnRetraitAvantLEntreeEnVigueur() {
        // Act & Assert
        assertThatExceptionOfType(DateEffetInvalide.class)
                .isThrownBy(() -> sarm.retirer(CatalogueFabrique.DEBUT.minusDays(1)));
    }

    @Test
    void doitCorrespondreAUneValeurEnVigueurDuMemeCatalogue() {
        // Act
        Correspondance correspondance = sarm.correspondre(new CorrespondanceId(UUID.randomUUID()), pathogenes.id(), mrsa,
                RETRAIT);

        // Assert
        assertThat(correspondance.cible()).isEqualTo(sarm.id());
        assertThat(correspondance.locataire()).isEqualTo(sarm.locataire());
        assertThat(correspondance.appartientA(pathogenes.id())).isTrue();
        assertThat(correspondance.origine()).isEqualTo(mrsa);
        assertThat(correspondance.periode()).isEqualTo(PeriodeEffet.ouverteLe(RETRAIT));
    }

    @Test
    void doitRefuserPourCibleUneValeurDUnAutreCatalogue() {
        // Arrange
        Catalogue precautions = CatalogueFabrique.catalogue(pathogenes.locataire(), "type-precaution");
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> sarm.correspondre(id, precautions.id(), mrsa, RETRAIT))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(CIBLE_INVALIDE);
    }

    @Test
    void doitRefuserPourCibleUneValeurRetiree() {
        // Arrange
        sarm.retirer(RETRAIT);
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> sarm.correspondre(id, pathogenes.id(), mrsa, RETRAIT))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(CIBLE_INVALIDE);
    }

    @Test
    void doitFermerLAncienneEtOuvrirLaRemplacanteLeMemeJour() {
        // Arrange
        Correspondance ancienne = CatalogueFabrique.correspondance(sarm, mrsa);
        ValeurCatalogue staphylocoque = CatalogueFabrique.valeur(pathogenes, "STAPH");

        // Act
        Correspondance remplacante = ancienne.remplacerPar(staphylocoque, new CorrespondanceId(UUID.randomUUID()),
                RETRAIT);

        // Assert
        assertThat(ancienne.periode().effetAu()).contains(RETRAIT);
        assertThat(remplacante.cible()).isEqualTo(staphylocoque.id());
        assertThat(remplacante.origine()).isEqualTo(mrsa);
        assertThat(remplacante.periode()).isEqualTo(PeriodeEffet.ouverteLe(RETRAIT));
    }

    @Test
    void doitRefuserDeRemplacerUneCorrespondanceFermee() {
        // Arrange
        Correspondance ancienne = CatalogueFabrique.correspondance(sarm, mrsa);
        ancienne.remplacerPar(sarm, new CorrespondanceId(UUID.randomUUID()), RETRAIT);
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceRemplacee.class)
                .isThrownBy(() -> ancienne.remplacerPar(sarm, id, RETRAIT.plusDays(1)));
    }

    @Test
    void doitRefuserUnRemplacementAvantLEntreeEnVigueur() {
        // Arrange
        Correspondance ancienne = CatalogueFabrique.correspondance(sarm, mrsa);
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(DateEffetInvalide.class)
                .isThrownBy(() -> ancienne.remplacerPar(sarm, id, CatalogueFabrique.DEBUT.minusDays(1)));
    }

    @Test
    void doitLaisserOuverteLaCorrespondanceSiLaNouvelleCibleEstRefusee() {
        // Arrange
        Correspondance ancienne = CatalogueFabrique.correspondance(sarm, mrsa);
        ValeurCatalogue retiree = CatalogueFabrique.valeur(pathogenes, "ERV");
        retiree.retirer(CatalogueFabrique.DEBUT);
        CorrespondanceId id = new CorrespondanceId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ancienne.remplacerPar(retiree, id, RETRAIT));
    }

    @Test
    void doitRestaurerUneCorrespondanceAvecSonIdentite() {
        // Arrange
        Correspondance correspondance = CatalogueFabrique.correspondance(sarm, mrsa);

        // Act
        Correspondance relue = new Correspondance(correspondance.identite(), correspondance.origine(),
                correspondance.cible(), new PeriodeEffet(CatalogueFabrique.DEBUT, Optional.empty()));

        // Assert
        assertThat(relue.id()).isEqualTo(correspondance.id());
        assertThat(relue.appartientA(new ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CatalogueId(UUID.randomUUID())))
                .isFalse();
    }
}
