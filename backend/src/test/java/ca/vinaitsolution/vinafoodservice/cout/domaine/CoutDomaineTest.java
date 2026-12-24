package ca.vinaitsolution.vinafoodservice.cout.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.cout.domaine.entite.BornesIntervalle;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.BornesHorsPortee;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;
import ca.vinaitsolution.vinafoodservice.cout.domaine.politique.PolitiqueOffreLaMoinsChere;
import ca.vinaitsolution.vinafoodservice.cout.domaine.service.CalculCoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.CauseSansCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.CoutLigne;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.CoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.IntervalleCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.LigneACouter;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.PermissionCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

/** Domaine du coût de revient (VF-06, ADR 0116) : bornes, offres, politique, calcul d'une recette, bornes versionnées. */
class CoutDomaineTest {

    private static final UUID PETIT = new UUID(0, 1);
    private static final UUID GRAND = new UUID(0, 2);
    private static final DenreeId POULET = new DenreeId(UUID.randomUUID());
    private static final DenreeId LAIT = new DenreeId(UUID.randomUUID());
    private static final Acteur AUTEUR = new Acteur("conseillere-essai");
    private static final Instant INSTANT = Instant.parse("2026-12-04T15:00:00Z");

    @Test
    void doitConserverDesBornesAuCent() {
        // Act
        Bornes bornes = new Bornes(new BigDecimal("0.7"), new BigDecimal("1.2"));

        // Assert
        assertThat(bornes.basse()).isEqualByComparingTo("0.70").hasScaleOf(2);
        assertThat(bornes.haute()).hasScaleOf(2);
    }

    @Test
    void doitRefuserDesBornesAbsentesSurLeurChamp() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Bornes.saisies(Optional.empty(), Optional.empty()))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("borneBasse", Bornes.BORNE_INVALIDE), new ErreurChamp("borneHaute", Bornes.BORNE_INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "10000.01", "0.001"})
    void doitRefuserUneBorneHorsDesLimitesOuAuDelaDuCent(String basse) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> Bornes.saisies(Optional.of(new BigDecimal(basse)), Optional.of(BigDecimal.TEN)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("borneBasse", Bornes.BORNE_INVALIDE));
    }

    @Test
    void doitRefuserUneBorneHauteInvalideSansJugerLOrdre() {
        // Act
        List<ErreurChamp> erreurs = Bornes.erreurs(Optional.of(new BigDecimal("0.70")), Optional.of(new BigDecimal("0.001")));

        // Assert
        assertThat(erreurs).containsExactly(new ErreurChamp("borneHaute", Bornes.BORNE_INVALIDE));
    }

    @ParameterizedTest
    @CsvSource({"1.20, 0.70", "1.00, 1.00"})
    void doitRefuserUneBorneHauteQuiNeDepassePasLaBasse(String basse, String haute) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new Bornes(new BigDecimal(basse), new BigDecimal(haute)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("borneHaute", Bornes.ORDRE));
    }

    @Test
    void doitAdmettreLesBornesExtremes() {
        // Act
        Bornes bornes = Bornes.saisies(Optional.of(new BigDecimal("0.01")), Optional.of(new BigDecimal("10000")));

        // Assert
        assertThat(bornes.haute()).isEqualByComparingTo("10000");
    }

    @ParameterizedTest
    @CsvSource({"0.69, MOINS_CHER", "0.70, NEUTRE", "1.20, NEUTRE", "1.21, PLUS_CHER"})
    void doitClasserLeCoutParPortionLesBornesEtantNeutres(String cout, IntervalleCout attendu) {
        // Arrange
        Bornes bornes = new Bornes(new BigDecimal("0.70"), new BigDecimal("1.20"));

        // Act
        IntervalleCout intervalle = bornes.classer(new BigDecimal(cout));

        // Assert
        assertThat(intervalle).isEqualTo(attendu);
    }

    @Test
    void doitRamenerLePrixALUnitePrincipaleSansArrondir() {
        // Arrange
        Offre offre = offre(PETIT, PETIT, "89.50", "18");

        // Act
        BigDecimal unitaire = offre.coutUnitaire();

        // Assert
        assertThat(unitaire).isEqualByComparingTo("4.972222222222222222222222222222222");
    }

    @Test
    void doitRefuserUneOffreSansPrixPositif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> offre(PETIT, PETIT, "0", "1"));
    }

    @Test
    void doitRefuserUnConditionnementSansFacteurPositif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> offre(PETIT, PETIT, "1", "0"));
    }

    @Test
    void doitExpliquerPourquoiUneLigneNEstPasChiffree() {
        // Arrange
        Optional<Offre> offre = Optional.of(offre(PETIT, PETIT, "10", "1"));

        // Act
        Optional<CauseSansCout> inconvertible = new CoutLigne(ligne(POULET, null), offre).cause();

        // Assert
        assertThat(inconvertible).contains(CauseSansCout.SANS_CONVERSION);
        assertThat(new CoutLigne(ligne(POULET, "1"), Optional.empty()).cause()).contains(CauseSansCout.SANS_PRIX);
        assertThat(new CoutLigne(ligne(POULET, "1"), offre).cause()).isEmpty();
        assertThat(new CoutLigne(ligne(POULET, null), offre).cout()).isEmpty();
    }

    @Test
    void doitArrondirLeCoutDUneLigneAuCentDemiSuperieur() {
        // Arrange
        CoutLigne ligne = new CoutLigne(ligne(POULET, "0.5"), Optional.of(offre(PETIT, PETIT, "0.01", "1")));

        // Act
        Optional<BigDecimal> cout = ligne.cout();

        // Assert
        assertThat(cout).get().isEqualTo(new BigDecimal("0.01"));
        assertThat(ligne.coutExact()).get().isEqualTo(new BigDecimal("0.005"));
    }

    @Test
    void doitArrondirLaRecetteUneSeuleFoisSurLaSommeExacte() {
        // Arrange
        Offre tiers = offre(PETIT, PETIT, "1", "3");
        List<CoutLigne> lignes = List.of(new CoutLigne(ligne(POULET, "1"), Optional.of(tiers)),
                new CoutLigne(ligne(LAIT, "1"), Optional.of(tiers)), new CoutLigne(ligne(POULET, "1"), Optional.of(tiers)));

        // Act
        CoutRecette recette = new CoutRecette(3, lignes);

        // Assert
        assertThat(recette.cout()).isEqualTo(new BigDecimal("1.00"));
        assertThat(recette.coutParPortion()).isEqualTo(new BigDecimal("0.33"));
        assertThat(recette.estPartiel()).isFalse();
        assertThat(recette.lignes()).hasSize(3);
    }

    @Test
    void doitNeClasserNiUnCoutPartielNiUnTypeSansBornes() {
        // Arrange
        Optional<Bornes> bornes = Optional.of(new Bornes(new BigDecimal("0.10"), new BigDecimal("0.50")));
        CoutRecette partiel = new CoutRecette(1, List.of(new CoutLigne(ligne(POULET, "1"), Optional.empty())));
        CoutRecette complet = new CoutRecette(1, List.of(new CoutLigne(ligne(POULET, "1"), Optional.of(offre(PETIT, PETIT, "1", "1")))));

        // Act
        Optional<IntervalleCout> intervalle = partiel.intervalle(bornes);

        // Assert
        assertThat(intervalle).isEmpty();
        assertThat(partiel.estPartiel()).isTrue();
        assertThat(partiel.cout()).isEqualTo(new BigDecimal("0.00"));
        assertThat(complet.intervalle(Optional.empty())).isEmpty();
        assertThat(complet.intervalle(bornes)).contains(IntervalleCout.PLUS_CHER);
    }

    @Test
    void doitChiffrerLeLotDUnePortion() {
        // Arrange
        CoutRecette recette = new CoutRecette(4, List.of(new CoutLigne(ligne(POULET, "1"), Optional.of(offre(PETIT, PETIT, "1", "3")))));

        // Act
        BigDecimal lot = recette.coutPour(1);

        // Assert
        assertThat(lot).isEqualTo(new BigDecimal("0.08"));
    }

    @Test
    void doitChiffrerLeLotSurLaSommeExacteArrondieUneSeuleFois() {
        // Arrange
        Offre tiers = offre(PETIT, PETIT, "1", "3");
        CoutRecette recette = new CoutRecette(3, List.of(new CoutLigne(ligne(POULET, "1"), Optional.of(tiers))));

        // Act
        BigDecimal lot = recette.coutPour(10);

        // Assert
        assertThat(recette.cout()).isEqualTo(new BigDecimal("0.33"));
        assertThat(lot).isEqualTo(new BigDecimal("1.11"));
    }

    @Test
    void doitChiffrerLeLotDesPortionsDeBaseAuCoutDeLaRecette() {
        // Arrange
        CoutRecette recette = new CoutRecette(4, List.of(new CoutLigne(ligne(POULET, "1"), Optional.of(offre(PETIT, PETIT, "7.455", "1")))));

        // Act
        BigDecimal lot = recette.coutPour(4);

        // Assert
        assertThat(lot).isEqualTo(recette.cout()).isEqualTo(new BigDecimal("7.46"));
    }

    @Test
    void doitChiffrerUnLotPartielCommeUnMinimum() {
        // Arrange
        CoutRecette partiel = new CoutRecette(2, List.of(new CoutLigne(ligne(POULET, "1"), Optional.of(offre(PETIT, PETIT, "3", "1"))),
                new CoutLigne(ligne(LAIT, "1"), Optional.empty())));

        // Act
        BigDecimal lot = partiel.coutPour(5);

        // Assert
        assertThat(lot).isEqualTo(new BigDecimal("7.50"));
        assertThat(partiel.estPartiel()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void doitRefuserUnLotSansPortion(int portions) {
        // Arrange
        CoutRecette recette = new CoutRecette(1, List.of());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> recette.coutPour(portions));
    }

    @Test
    void doitRefuserUneRecetteSansPortion() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CoutRecette(0, List.of()));
    }

    @Test
    void doitRetenirLOffreLaMoinsChereParUnitePrincipale() {
        // Arrange
        Offre caisseDe18 = offre(GRAND, GRAND, "89.50", "18");
        Offre caisseDe10 = offre(PETIT, PETIT, "52.00", "10");

        // Act
        Optional<Offre> retenue = new PolitiqueOffreLaMoinsChere().retenir(List.of(caisseDe10, caisseDe18));

        // Assert
        assertThat(retenue).contains(caisseDe18);
        assertThat(new PolitiqueOffreLaMoinsChere().retenir(List.of())).isEmpty();
    }

    @Test
    void doitDepartagerParFournisseurPuisParArticle() {
        // Arrange
        Offre grandFournisseur = offre(PETIT, GRAND, "10", "1");
        Offre petitFournisseurGrandArticle = offre(GRAND, PETIT, "10", "1");
        Offre petitFournisseurPetitArticle = offre(PETIT, PETIT, "20", "2");

        // Act
        Optional<Offre> retenue = new PolitiqueOffreLaMoinsChere()
                .retenir(List.of(grandFournisseur, petitFournisseurGrandArticle, petitFournisseurPetitArticle));

        // Assert
        assertThat(retenue).contains(petitFournisseurPetitArticle);
    }

    @Test
    void doitChiffrerChaqueLigneAvecLesOffresDeSaDenree() {
        // Arrange
        CalculCoutRecette calcul = new CalculCoutRecette(new PolitiqueOffreLaMoinsChere());
        Offre lait = offre(PETIT, PETIT, "21.40", "16");

        // Act
        CoutRecette recette = calcul.chiffrer(10, List.of(ligne(LAIT, "0.3"), ligne(POULET, "1.5")), Map.of(LAIT, List.of(lait)));

        // Assert
        assertThat(recette.lignes()).extracting(CoutLigne::offre).containsExactly(Optional.of(lait), Optional.empty());
        assertThat(recette.cout()).isEqualTo(new BigDecimal("0.40"));
    }

    @Test
    void doitDefinirPuisRemplacerDesBornesSurLaVersionLue() {
        // Arrange
        BornesIntervalle premieres = BornesIntervalle.definir(new LocataireId(PETIT), new TypePlatId(PETIT), bornes("0.70"),
                new Modification(VersionAgregat.INITIALE, AUTEUR, INSTANT));

        // Act
        BornesIntervalle remplacees = premieres.remplacer(bornes("0.80"), new Modification(new VersionAgregat(1), AUTEUR, INSTANT));

        // Assert
        assertThat(premieres.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(remplacees.revision().version()).isEqualTo(new VersionAgregat(2));
        assertThat(remplacees.bornes().basse()).isEqualByComparingTo("0.80");
        assertThat(remplacees.revision().auteur()).contains(AUTEUR);
    }

    @Test
    void doitRefuserDesBornesPrepareesSurUneAutreVersion() {
        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> BornesIntervalle.definir(new LocataireId(PETIT),
                new TypePlatId(PETIT), bornes("0.70"), new Modification(new VersionAgregat(1), AUTEUR, INSTANT)));
    }

    @ParameterizedTest
    @MethodSource("constructionsIncompletes")
    void doitExigerChaqueComposante(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> constructionsIncompletes() {
        BornesIntervalle valides = BornesIntervalle.definir(new LocataireId(PETIT), new TypePlatId(PETIT), bornes("0.70"),
                new Modification(VersionAgregat.INITIALE, AUTEUR, INSTANT));
        return Stream.of(() -> new BornesIntervalle(null, valides.typePlat(), valides.bornes(), valides.revision()),
                () -> new BornesIntervalle(valides.locataire(), null, valides.bornes(), valides.revision()),
                () -> new BornesIntervalle(valides.locataire(), valides.typePlat(), null, valides.revision()),
                () -> new BornesIntervalle(valides.locataire(), valides.typePlat(), valides.bornes(), null),
                () -> new LigneACouter(1, null, Optional.empty()), () -> new LigneACouter(1, POULET, null),
                () -> new CoutLigne(null, Optional.empty()), () -> new CoutLigne(ligne(POULET, "1"), null),
                () -> new Offre(null, new FournisseurId(PETIT), conditionnement("1"), BigDecimal.ONE),
                () -> new Offre(new ArticleId(PETIT), null, conditionnement("1"), BigDecimal.ONE),
                () -> new Offre(new ArticleId(PETIT), new FournisseurId(PETIT), null, BigDecimal.ONE),
                () -> new Offre.Conditionnement(null, "Caisse", BigDecimal.ONE), () -> new Offre.Conditionnement("C-1", null, BigDecimal.ONE),
                () -> new CalculCoutRecette(null), () -> new SiteId(null), () -> new TypePlatId(null), () -> new DenreeId(null),
                () -> new FournisseurId(null), () -> new ArticleId(null));
    }

    @Test
    void doitNommerLesPermissionsEtLesRefusDuModule() {
        // Act
        List<String> codes = List.of(PermissionCout.LIRE.code(), PermissionCout.ECRIRE.code());

        // Assert
        assertThat(codes).containsExactly("cout.lire", "cout.ecrire");
        assertThat(new SiteCoutIntrouvable().getMessage()).isEqualTo(SiteCoutIntrouvable.CODE);
        assertThat(new BornesHorsPortee().getMessage()).isEqualTo(BornesHorsPortee.CODE);
    }

    private static Offre offre(UUID article, UUID fournisseur, String prix, String facteur) {
        return new Offre(new ArticleId(article), new FournisseurId(fournisseur), conditionnement(facteur), new BigDecimal(prix));
    }

    private static Offre.Conditionnement conditionnement(String facteur) {
        return new Offre.Conditionnement("C-1", "Caisse", new BigDecimal(facteur));
    }

    private static LigneACouter ligne(DenreeId denree, String quantite) {
        return new LigneACouter(1, denree, Optional.ofNullable(quantite).map(BigDecimal::new));
    }

    @ParameterizedTest
    @CsvSource({"00000000-0000-0000-0000-0000000000b2, 0.300", "00000000-0000-0000-0000-0000000000b1, 300"})
    void doitConvertirDansLUnitePrincipaleDeLaDenree(UUID unite, BigDecimal attendue) {
        // Arrange
        ConversionsDenree lait = conversionsDuLait();

        // Act
        Optional<BigDecimal> convertie = lait.enUnitePrincipale(new BigDecimal("300"), unite);

        // Assert
        assertThat(convertie).get().isEqualTo(attendue);
    }

    @Test
    void doitNeRienConvertirDansUneUniteSansConversion() {
        // Arrange
        ConversionsDenree lait = conversionsDuLait();

        // Act
        Optional<BigDecimal> convertie = lait.enUnitePrincipale(BigDecimal.ONE, new UUID(0, 0xB3));

        // Assert
        assertThat(convertie).isEmpty();
    }

    @Test
    void doitExigerLUnitePrincipaleDesConversions() {
        // Act & Assert
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new ConversionsDenree(null, Map.of()));
    }

    /** Lait : litre (b1) en unité principale, millilitre (b2) converti au facteur 0,001. */
    private static ConversionsDenree conversionsDuLait() {
        return new ConversionsDenree(new UUID(0, 0xB1), Map.of(new UUID(0, 0xB2), new BigDecimal("0.001")));
    }

    private static Bornes bornes(String basse) {
        return new Bornes(new BigDecimal(basse), new BigDecimal("1.50"));
    }
}
