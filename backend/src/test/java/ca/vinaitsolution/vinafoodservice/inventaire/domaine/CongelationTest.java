package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.RetraitCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.RetraitParInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Emplacement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ProduitCongele;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeProduitCongele;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.LotsFabrique.JOUR;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/** Registre de congélation : date limite calculée, cohérence du produit, retraits (VF-12, EF-44 ; ADR 0133). */
class CongelationTest {

    private final Ecriture ecriture = LotsFabrique.ecriture(InventaireFabrique.locataire(), InventaireFabrique.site());

    @Test
    void doitCalculerLaDateLimiteDUtilisation() {
        // Arrange
        Congelation congelation = LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "12");

        // Act
        LocalDate limite = congelation.utiliserAuPlusTard();

        // Assert
        assertThat(limite).isEqualTo(LocalDate.of(2027, 3, 1));
    }

    @Test
    void doitAccepterUnRetraitJusquAuResteDUnSurplus() {
        // Arrange
        Congelation congelation = LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "12");

        // Act
        Throwable erreur = catchThrowable(() -> congelation.verifierRetrait(new BigDecimal("8"), new BigDecimal("4")));

        // Assert
        assertThat(erreur).isNull();
    }

    @Test
    void doitRefuserUnRetraitAuDelaDuResteDUnSurplus() {
        // Arrange
        Congelation congelation = LotsFabrique.surplus(ecriture, new SurplusId(UUID.randomUUID()), "12");

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class,
                () -> congelation.verifierRetrait(new BigDecimal("8"), new BigDecimal("4.5")));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("quantite", Congelation.QUANTITE_DEPASSEE));
    }

    @Test
    void doitRenvoyerLeRetraitDUneDenreeAuxMouvementsDeLInventaire() {
        // Arrange
        Lot lot = LotsFabrique.lot(ecriture, InventaireFabrique.denree(), InventaireFabrique.unite(), JOUR.plusMonths(3));
        Congelation congelation = LotsFabrique.denree(ecriture, lot, "5");

        // Act
        Throwable erreur = catchThrowable(() -> congelation.verifierRetrait(BigDecimal.ZERO, BigDecimal.ONE));

        // Assert
        assertThat(erreur).isInstanceOf(RetraitParInventaire.class);
        assertThat(congelation.produit().lot()).contains(lot.id());
    }

    @Test
    void doitRefuserUneDenreeSansUniteOuUnSurplusAvecUnite() {
        // Arrange
        Lot lot = LotsFabrique.lot(ecriture, InventaireFabrique.denree(), InventaireFabrique.unite(), JOUR);
        Emplacement emplacement = new Emplacement(LotsFabrique.lieu(), "Congélateur", Optional.empty());

        // Act
        Throwable denreeSansUnite = catchThrowable(() -> new Congelation(new CongelationId(UUID.randomUUID()), ecriture,
                ProduitCongele.denree(lot.denree(), lot.id(), "Bœuf"), new Congelation.Quantite(BigDecimal.ONE, Optional.empty()),
                LotsFabrique.troisMois(JOUR), emplacement));

        // Assert
        assertThat(denreeSansUnite).isInstanceOf(IllegalArgumentException.class);
        assertThat(catchThrowable(() -> new Congelation(new CongelationId(UUID.randomUUID()), ecriture,
                ProduitCongele.surplus(new SurplusId(UUID.randomUUID()), "Soupe"),
                new Congelation.Quantite(BigDecimal.ONE, Optional.of(lot.unite())), LotsFabrique.troisMois(JOUR), emplacement)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "100000000"})
    void doitRefuserUneQuantiteCongeleeNulleNegativeOuHorsBornes(String quantite) {
        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class,
                () -> new Congelation.Quantite(new BigDecimal(quantite), Optional.empty()));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("quantite", BornesQuantite.QUANTITE_INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "100000000"})
    void doitRefuserUnRetraitNulNegatifOuHorsBornes(String quantite) {
        // Arrange
        CongelationId congelation = new CongelationId(UUID.randomUUID());

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class,
                () -> new RetraitCongelation(UUID.randomUUID(), congelation, new BigDecimal(quantite), ecriture));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("quantite", BornesQuantite.QUANTITE_INVALIDE));
    }

    @Test
    void doitAccepterUnRetraitPositif() {
        // Arrange
        CongelationId congelation = new CongelationId(UUID.randomUUID());

        // Act
        RetraitCongelation retrait = new RetraitCongelation(UUID.randomUUID(), congelation, new BigDecimal("2"), ecriture);

        // Assert
        assertThat(retrait.congelation()).isEqualTo(congelation);
    }

    @Test
    void doitRefuserUnProduitIncoherentAvecSonType() {
        // Arrange
        Optional<SurplusId> surplus = Optional.of(new SurplusId(UUID.randomUUID()));

        // Act
        Throwable denreeAvecSurplus = catchThrowable(() -> new ProduitCongele(TypeProduitCongele.DENREE, "Bœuf",
                Optional.of(InventaireFabrique.denree()), Optional.of(LotsFabrique.lotId()), surplus));

        // Assert
        assertThat(denreeAvecSurplus).isInstanceOf(IllegalArgumentException.class);
        assertThat(catchThrowable(() -> new ProduitCongele(TypeProduitCongele.DENREE, "Bœuf", Optional.empty(),
                Optional.of(LotsFabrique.lotId()), Optional.empty()))).isInstanceOf(IllegalArgumentException.class);
        assertThat(catchThrowable(() -> new ProduitCongele(TypeProduitCongele.DENREE, "Bœuf", Optional.of(InventaireFabrique.denree()),
                Optional.empty(), Optional.empty()))).isInstanceOf(IllegalArgumentException.class);
        assertThat(catchThrowable(() -> new ProduitCongele(TypeProduitCongele.SURPLUS, "Soupe", Optional.empty(), Optional.empty(),
                Optional.empty()))).isInstanceOf(IllegalArgumentException.class);
        assertThat(catchThrowable(() -> new ProduitCongele(TypeProduitCongele.SURPLUS, "Soupe", Optional.of(InventaireFabrique.denree()),
                Optional.empty(), surplus))).isInstanceOf(IllegalArgumentException.class);
        assertThat(catchThrowable(() -> new ProduitCongele(TypeProduitCongele.SURPLUS, "Soupe", Optional.empty(),
                Optional.of(LotsFabrique.lotId()), surplus))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRetirerLesEspacesDeLaPrecisionEtLaBornerASoixanteCaracteres() {
        // Arrange
        String soixante = "P".repeat(Emplacement.PRECISION_MAX);

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class,
                () -> new Emplacement(LotsFabrique.lieu(), "Congélateur", Optional.of(soixante + "P")));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("precision", Emplacement.PRECISION_TROP_LONGUE));
        assertThat(new Emplacement(LotsFabrique.lieu(), "C", Optional.of(soixante)).precision()).contains(soixante);
        assertThat(new Emplacement(LotsFabrique.lieu(), "C", Optional.of("  ")).precision()).isEmpty();
        assertThat(new Emplacement(LotsFabrique.lieu(), "C", Optional.of(" Bac 2 ")).precision()).contains("Bac 2");
    }
}
