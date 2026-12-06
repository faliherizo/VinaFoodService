package ca.vinaitsolution.vinafoodservice.inventaire.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.AjusterInventaireCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CompterCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.critere.CriteresMouvements;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.AnalysePositions;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.PeriodeLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.PresentationLignes;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.AjustementValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.ComptageValidation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.validator.ComptageValidee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.BilanDenreeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DernierComptageVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LignePriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferenceInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.AlerteStock;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MotifId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.LE;
import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

/** Décisions de l'application de l'inventaire hors base : alertes, révélation du théorique, périodes, validations. */
class ServicesInventaireTest {

    private static final ZoneId FUSEAU = ZoneId.of("America/Toronto");
    private static final LocalDate DEBUT = LocalDate.parse("2026-01-01");
    private final LocataireId locataire = InventaireFabrique.locataire();
    private final UniteId kg = InventaireFabrique.unite();
    private final UniteId tonne = InventaireFabrique.unite();
    private final DenreeId farine = InventaireFabrique.denree();

    @Test
    void doitSignalerUnStockNegatifPuisUnEcartHorsSeuil() {
        // Arrange
        UUID negative = UUID.randomUUID();
        UUID horsSeuil = UUID.randomUUID();
        UUID nulle = UUID.randomUUID();
        List<PositionVue> positions = List.of(new PositionVue(negative, q("-1"), q("-2")),
                new PositionVue(horsSeuil, q("5"), q("10")), new PositionVue(nulle, BigDecimal.ZERO, BigDecimal.ZERO));
        List<DernierComptageVue> comptages = List.of(new DernierComptageVue(horsSeuil, q("5"), LE, q("10")));

        // Act
        AnalysePositions analyse = AnalysePositions.de(positions, comptages, SeuilEcart.PAR_DEFAUT);

        // Assert
        assertThat(analyse.nombre(AlerteStock.STOCK_NEGATIF)).isEqualTo(1);
        assertThat(analyse.nombre(AlerteStock.ECART_HORS_SEUIL)).isEqualTo(1);
        assertThat(analyse.alerte(new PositionVue(nulle, BigDecimal.ZERO, BigDecimal.ZERO))).isEmpty();
        assertThat(analyse.nombreEnStock()).isEqualTo(2);
        assertThat(analyse.valeur()).isEqualByComparingTo("8");
        assertThat(analyse.constate(horsSeuil)).get().satisfies(constate -> assertThat(constate.ecart()).isEqualByComparingTo("-5"));
    }

    @ParameterizedTest
    @CsvSource({"true,false,false,false", "false,false,false,true", "true,true,false,true", "true,false,true,true"})
    void doitReveleLeTheoriqueHorsComptageAveugleOuPourUnEcartAConfirmer(boolean aveugle, boolean aConfirmer, boolean terminee,
                                                                         boolean attendu) {
        // Act
        boolean revele = PresentationLignes.estRevele(aveugle, aConfirmer, terminee);

        // Assert
        assertThat(revele).isEqualTo(attendu);
    }

    @Test
    void doitPresenterUneLigneNonCompteeAvecSonTheoriqueSansEcart() {
        // Arrange
        DenreeInventaireVue denree = denree(true);

        // Act
        LignePriseVue ligne = PresentationLignes.ligne(denree, new PresentationLignes.Compte(Optional.empty(), false), Optional.of(q("4")));

        // Assert
        assertThat(ligne.revele()).get().satisfies(revele -> {
            assertThat(revele.theorique()).isEqualByComparingTo("4");
            assertThat(revele.ecart()).isEmpty();
        });
    }

    @Test
    void doitLireDepuisUnJourSansFin() {
        // Act
        CriteresMouvements depuis = PeriodeLecture.criteres(Optional.empty(), Optional.of(DEBUT), Optional.empty(), FUSEAU);

        // Assert
        assertThat(depuis.du()).isPresent();
        assertThat(depuis.au()).isEmpty();
    }

    @Test
    void doitLireJusquALaFinDUnJourInclus() {
        // Act
        CriteresMouvements jusqua = PeriodeLecture.criteres(Optional.empty(), Optional.empty(), Optional.of(DEBUT), FUSEAU);

        // Assert
        assertThat(jusqua.au()).contains(DEBUT.plusDays(1).atStartOfDay(FUSEAU).toInstant());
    }

    @Test
    void doitRefuserUnePeriodeDePlusDe366Jours() {
        // Act
        ValidationEchouee tropLongue = catchThrowableOfType(ValidationEchouee.class,
                () -> PeriodeLecture.criteres(Optional.empty(), Optional.of(DEBUT), Optional.of(DEBUT.plusDays(366)), FUSEAU));

        // Assert
        assertThat(tropLongue.erreurs()).containsExactly(new ErreurChamp("du", PeriodeLecture.PERIODE_INVALIDE));
    }

    @Test
    void doitCumulerLesTotauxDuBilan() {
        // Act
        BilanDenreeVue.Totaux totaux = BilanDenreeVue.Totaux.NULS.plus(q("2"), q("3")).plus(q("1"), q("1.5"));

        // Assert
        assertThat(totaux.quantite()).isEqualByComparingTo("3");
        assertThat(totaux.valeur()).isEqualByComparingTo("4.5");
    }

    @Test
    void doitRefuserUneQuantiteQuiDepasseLesBornesApresConversion() {
        // Arrange
        ComptageValidation validation = new ComptageValidation(denrees(denree(true)));
        CompterCommande.Saisie saisie = new CompterCommande.Saisie(farine, new QuantiteSaisie(Optional.of(q("2000")), Optional.of(tonne)),
                false);

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class, () -> validation.valider(locataire, saisie, true));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("quantite", BornesQuantite.QUANTITE_INVALIDE));
    }

    @Test
    void doitCompterUneDenreeRetireeDejaDansLaPrise() {
        // Arrange
        ComptageValidation validation = new ComptageValidation(denrees(denree(false)));
        CompterCommande.Saisie saisie = new CompterCommande.Saisie(farine, new QuantiteSaisie(Optional.of(q("2")), Optional.of(kg)), false);

        // Act
        ComptageValidee dansLaPrise = validation.valider(locataire, saisie, true);

        // Assert
        assertThat(dansLaPrise.quantite()).isEqualByComparingTo("2");
    }

    @Test
    void doitRefuserDAjouterUneDenreeRetireeALaPrise() {
        // Arrange
        ComptageValidation validation = new ComptageValidation(denrees(denree(false)));
        CompterCommande.Saisie saisie = new CompterCommande.Saisie(farine, new QuantiteSaisie(Optional.of(q("2")), Optional.of(kg)), false);

        // Act
        ValidationEchouee horsPrise = catchThrowableOfType(ValidationEchouee.class, () -> validation.valider(locataire, saisie, false));

        // Assert
        assertThat(horsPrise.erreurs()).containsExactly(new ErreurChamp("denreeId", AjustementValidation.DENREE_INCONNUE));
    }

    @Test
    void doitRefuserUnMotifSuspenduEtUneUniteAbsente() {
        // Arrange
        MotifId suspendu = new MotifId(UUID.randomUUID());
        AjustementValidation validation = new AjustementValidation(denrees(denree(true)), (tenant, role) -> List.of(
                new ReferenceInventaireVue(suspendu.valeur(), "BRIS", Map.of("fr-CA", "Bris"), false)));
        AjusterInventaireCommande.Saisie saisie = new AjusterInventaireCommande.Saisie(Optional.of(farine),
                new QuantiteSaisie(Optional.of(q("-1")), Optional.empty()), Optional.of(suspendu), Optional.empty());

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class, () -> validation.valider(locataire, saisie));

        // Assert
        assertThat(erreur.erreurs()).containsExactlyInAnyOrder(new ErreurChamp("uniteId", "inventaire.unite.inconvertible"),
                new ErreurChamp("motifId", AjustementValidation.MOTIF_INCONNU));
    }

    @Test
    void doitRefuserUnMotifAbsentDuCatalogue() {
        // Arrange
        AjustementValidation validation = new AjustementValidation(denrees(denree(true)), (tenant, role) -> List.of(
                new ReferenceInventaireVue(UUID.randomUUID(), "DON", Map.of("fr-CA", "Don"), true)));
        AjusterInventaireCommande.Saisie saisie = new AjusterInventaireCommande.Saisie(Optional.of(farine),
                new QuantiteSaisie(Optional.of(q("-1")), Optional.of(kg)), Optional.of(new MotifId(UUID.randomUUID())), Optional.empty());

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class, () -> validation.valider(locataire, saisie));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("motifId", AjustementValidation.MOTIF_INCONNU));
    }

    private DenreeInventaireVue denree(boolean estActive) {
        return new DenreeInventaireVue(farine.valeur(), "EPI-0003", "Farine", estActive,
                new ConversionsDenree(kg, Map.of(tonne.valeur(), q("1000"))));
    }

    private static DenreesInventaire denrees(DenreeInventaireVue denree) {
        return (tenant, demandees) -> demandees.contains(new DenreeId(denree.id())) ? Map.of(new DenreeId(denree.id()), denree) : Map.of();
    }
}
