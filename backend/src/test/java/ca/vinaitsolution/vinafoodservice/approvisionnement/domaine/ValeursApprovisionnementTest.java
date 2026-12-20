package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CanalFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.BonIndisponible;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CanalHorsPortee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeNonModifiable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeSansLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CommandeVide;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.FournisseurIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.FournisseurSansContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LigneIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.LignesTropNombreuses;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.ValidationParLAuteur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CompositionRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.NumeroLotFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Soldes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.InstanceOfAssertFactories.LIST;

/** Valeurs, canal, événement et exceptions du module approvisionnement (VF-09). */
class ValeursApprovisionnementTest {

    private static final LocalDate LUNDI = LocalDate.of(2026, 12, 7);
    private static final Acteur CHEF = new Acteur("chef-essai");
    private static final Instant INSTANT = Instant.parse("2026-12-05T15:00:00Z");

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void doitRefuserUnCommentaireVide(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Commentaire(texte))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST).containsExactly(new ErreurChamp("commentaire", Commentaire.INVALIDE));
    }

    @Test
    void doitRefuserUnCommentaireTropLong() {
        // Arrange
        String texte = "a".repeat(Commentaire.MAXIMUM + 1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Commentaire(texte));
    }

    @Test
    void doitAdmettreUnCommentaireDeLongueurMaximale() {
        // Act
        Commentaire commentaire = new Commentaire("a".repeat(Commentaire.MAXIMUM));

        // Assert
        assertThat(commentaire.valeur()).hasSize(Commentaire.MAXIMUM);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"sans-arobase", "deux@@exemple.ca", "a b@exemple.ca", "nom@domaine", "x@y.ca\nBcc: z@w.ca"})
    void doitRefuserUneAdresseCourrielMalFormee(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new AdresseCourriel(texte))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST).containsExactly(new ErreurChamp("courriel", AdresseCourriel.INVALIDE));
    }

    @Test
    void doitRefuserUneAdresseCourrielTropLongue() {
        // Arrange
        String texte = "a@" + "b".repeat(AdresseCourriel.MAXIMUM) + ".ca";

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new AdresseCourriel(texte));
    }

    @Test
    void doitAdmettreUneAdresseCourrielSimple() {
        // Act
        AdresseCourriel adresse = new AdresseCourriel("commandes@fournisseur-fictif.example");

        // Assert
        assertThat(adresse.valeur()).isEqualTo("commandes@fournisseur-fictif.example");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "#L-2611", "-L2611", "L\u00e92611", "L-2611;DROP", "L\n2611"})
    void doitRefuserUnNumeroDeLotDuFournisseurHorsDeSaForme(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NumeroLotFournisseur(texte))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp(NumeroLotFournisseur.CHAMP, NumeroLotFournisseur.INVALIDE));
    }

    @Test
    void doitRefuserUnNumeroDeLotDuFournisseurTropLong() {
        // Arrange
        String texte = "L" + "1".repeat(NumeroLotFournisseur.MAXIMUM);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NumeroLotFournisseur(texte));
    }

    @ParameterizedTest
    @ValueSource(strings = {"L-2611", "2611", "lot 12.a_b/3", " L-2611 "})
    void doitAdmettreUnNumeroDeLotDuFournisseurDeSaForme(String texte) {
        // Act
        NumeroLotFournisseur lot = new NumeroLotFournisseur(texte);

        // Assert
        assertThat(lot.valeur()).isEqualTo(texte.strip());
    }

    @Test
    void doitAdmettreUnNumeroDeLotDuFournisseurDeLongueurMaximale() {
        // Arrange
        String texte = "L" + "1".repeat(NumeroLotFournisseur.MAXIMUM - 1);

        // Act
        NumeroLotFournisseur lot = new NumeroLotFournisseur(texte);

        // Assert
        assertThat(lot.valeur()).hasSize(NumeroLotFournisseur.MAXIMUM);
    }

    @Test
    void doitLaisserVideUnNumeroDeLotNonInscrit() {
        // Act
        List<Optional<NumeroLotFournisseur>> saisis = Stream.of(Optional.<String>empty(), Optional.of("  "), Optional.of("L-1"))
                .map(NumeroLotFournisseur::saisi).toList();

        // Assert
        assertThat(saisis).containsExactly(Optional.empty(), Optional.empty(), Optional.of(new NumeroLotFournisseur("L-1")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "99999.001", "1.0001", "100000"})
    void doitRefuserUneQuantiteCommandeeHorsBornes(String valeur) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new QuantiteCommandee(new BigDecimal(valeur)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST)
                .containsExactly(new ErreurChamp("quantite", QuantiteCommandee.INVALIDE));
    }

    @Test
    void doitRefuserUneQuantiteCommandeeAbsente() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new QuantiteCommandee(null));
    }

    @ParameterizedTest
    @CsvSource({"0, true", "99999, false", "1.500, false", "2.0000, false"})
    void doitAdmettreUneQuantiteCommandeeDansLesBornes(String valeur, boolean estNulle) {
        // Act
        QuantiteCommandee quantite = new QuantiteCommandee(new BigDecimal(valeur));

        // Assert
        assertThat(quantite.estNulle()).isEqualTo(estNulle);
    }

    @Test
    void doitRefuserUnePeriodeSansDebut() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PeriodeBesoins(null, LUNDI))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST).containsExactly(new ErreurChamp("du", PeriodeBesoins.INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 31})
    void doitRefuserUnePeriodeInverseeOuTropLongue(int jours) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PeriodeBesoins(LUNDI, LUNDI.plusDays(jours)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(LIST).containsExactly(new ErreurChamp("au", PeriodeBesoins.INVALIDE));
    }

    @Test
    void doitRefuserUnePeriodeSansFin() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PeriodeBesoins(LUNDI, null));
    }

    @ParameterizedTest
    @CsvSource({"-1, false", "0, true", "30, true", "31, false"})
    void doitDireSiUnJourEstDansLaPeriode(int decalage, boolean attendu) {
        // Arrange
        PeriodeBesoins periode = new PeriodeBesoins(LUNDI, LUNDI.plusDays(30));

        // Act
        boolean contient = periode.contient(LUNDI.plusDays(decalage));

        // Assert
        assertThat(contient).isEqualTo(attendu);
        assertThat(periode.jours()).hasSize(31);
    }

    @ParameterizedTest
    @CsvSource({"2026, 1, C-2026-0001", "2027, 142, C-2027-0142", "2026, 999999, C-2026-999999"})
    void doitFormerLeNumeroDeCommande(int annee, int rang, String attendu) {
        // Act
        NumeroCommandeFournisseur numero = NumeroCommandeFournisseur.de(annee, rang);

        // Assert
        assertThat(numero.valeur()).isEqualTo(attendu);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1_000_000})
    void doitRefuserUnRangHorsBornes(int rang) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> NumeroCommandeFournisseur.de(2026, rang));
    }

    @Test
    void doitRefuserUnNumeroMalForme() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new NumeroCommandeFournisseur("BC-42"));
    }

    @Test
    void doitRefuserUnFacteurDeConditionnementNonPositif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Conditionnement("N-1", "Caisse", BigDecimal.ZERO));
    }

    @Test
    void doitRefuserUnPrixDOffreNonPositif() {
        // Arrange
        Conditionnement caisse = new Conditionnement("N-1", "Caisse", BigDecimal.TEN);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new OffreFournisseur(new ArticleId(UUID.randomUUID()),
                new DenreeId(UUID.randomUUID()), caisse, BigDecimal.ZERO));
    }

    @Test
    void doitRefuserDesPortionsDeBaseNonPositives() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CompositionRecette(new RecetteId(UUID.randomUUID()), "Sauté", 0, List.of()));
    }

    @Test
    void doitConvertirDansLUnitePrincipale() {
        // Arrange
        UniteId litre = new UniteId(UUID.randomUUID());
        UniteId ml = new UniteId(UUID.randomUUID());
        ConversionsDenree lait = new ConversionsDenree("Lait", litre, Map.of(ml, new BigDecimal("0.001")));

        // Act
        Optional<BigDecimal> enLitres = lait.enUnitePrincipale(new BigDecimal("300"), ml);

        // Assert
        assertThat(enLitres).hasValueSatisfying(valeur -> assertThat(valeur).isEqualByComparingTo("0.3"));
        assertThat(lait.enUnitePrincipale(BigDecimal.ONE, litre)).contains(BigDecimal.ONE);
        assertThat(lait.enUnitePrincipale(BigDecimal.ONE, new UniteId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    void doitCompterZeroPourUneDenreeSansSolde() {
        // Arrange
        DenreeId poulet = new DenreeId(UUID.randomUUID());
        Soldes soldes = new Soldes(Map.of(poulet, BigDecimal.ONE), Map.of());

        // Act
        BigDecimal stock = soldes.stock(poulet);

        // Assert
        assertThat(stock).isEqualTo(BigDecimal.ONE);
        assertThat(soldes.attendu(poulet)).isEqualTo(BigDecimal.ZERO);
        assertThat(Soldes.AUCUN.stock(poulet)).isEqualTo(BigDecimal.ZERO);
    }

    @Test
    void doitReconnaitreLAuteurDeLaDerniereSoumission() {
        // Arrange
        Validation soumise = Validation.soumise(CHEF, INSTANT);

        // Act
        boolean parLeChef = soumise.estSoumisePar(CHEF);

        // Assert
        assertThat(parLeChef).isTrue();
        assertThat(soumise.estSoumisePar(new Acteur("autre"))).isFalse();
        assertThat(Validation.AUCUNE.estSoumisePar(CHEF)).isFalse();
        assertThat(soumise.decidee(CHEF, INSTANT, Optional.empty()).decision()).contains(new Acte(CHEF, INSTANT));
    }

    @Test
    void doitNeModifierQueLeBrouillon() {
        // Act
        boolean brouillon = EtatCommandeFournisseur.BROUILLON.estModifiable();

        // Assert
        assertThat(brouillon).isTrue();
        assertThat(EtatCommandeFournisseur.A_VALIDER.estModifiable()).isFalse();
        assertThat(EtatCommandeFournisseur.ENVOYEE.estModifiable()).isFalse();
    }

    @Test
    void doitPrefixerLesPermissionsDuModule() {
        // Act
        Stream<String> codes = Stream.of(PermissionApprovisionnement.values()).map(PermissionApprovisionnement::code);

        // Assert
        assertThat(codes).containsExactly("approvisionnement.lire", "approvisionnement.ecrire", "approvisionnement.valider",
                "approvisionnement.configurer", "approvisionnement.recevoir");
    }

    @Test
    void doitReglerLeCanalSurLaVersionSuivante() {
        // Arrange
        Modification modification = new Modification(new VersionAgregat(2), CHEF, INSTANT);

        // Act
        CanalFournisseur canal = CanalFournisseur.regler(new LocataireId(UUID.randomUUID()), new FournisseurId(UUID.randomUUID()),
                Optional.of(new AdresseCourriel("commandes@nord.example")), modification);

        // Assert
        assertThat(canal.revision().version().numero()).isEqualTo(3);
        assertThat(canal.revision().auteur()).contains(CHEF);
        assertThat(canal.revision().le()).isEqualTo(INSTANT);
    }

    @Test
    void doitPorterLeCourrielDuCanalDansLEvenement() {
        // Act
        BonDeCommandeEmis emis = new BonDeCommandeEmis(new LocataireId(UUID.randomUUID()), UUID.randomUUID(),
                Optional.of("commandes@nord.example"));

        // Assert
        assertThat(emis.courriel()).contains("commandes@nord.example");
    }

    @ParameterizedTest
    @MethodSource("exceptions")
    void doitPorterLeCodeDeChaqueRefus(Supplier<ExceptionMetier> fabrique, String code) {
        // Act
        ExceptionMetier refus = fabrique.get();

        // Assert
        assertThat(refus.code()).isEqualTo(code);
    }

    static Stream<Arguments> exceptions() {
        return Stream.of(
                Arguments.of((Supplier<ExceptionMetier>) BonIndisponible::new, BonIndisponible.CODE),
                Arguments.of((Supplier<ExceptionMetier>) CanalHorsPortee::new, CanalHorsPortee.CODE),
                Arguments.of((Supplier<ExceptionMetier>) CommandeIntrouvable::new, CommandeIntrouvable.CODE),
                Arguments.of((Supplier<ExceptionMetier>) CommandeNonModifiable::new, CommandeNonModifiable.CODE),
                Arguments.of((Supplier<ExceptionMetier>) CommandeSansLigne::new, CommandeSansLigne.CODE),
                Arguments.of((Supplier<ExceptionMetier>) CommandeVide::new, CommandeVide.CODE),
                Arguments.of((Supplier<ExceptionMetier>) FournisseurIntrouvable::new, FournisseurIntrouvable.CODE),
                Arguments.of((Supplier<ExceptionMetier>) FournisseurSansContrat::new, FournisseurSansContrat.CODE),
                Arguments.of((Supplier<ExceptionMetier>) LigneIntrouvable::new, LigneIntrouvable.CODE),
                Arguments.of((Supplier<ExceptionMetier>) LignesTropNombreuses::new, LignesTropNombreuses.CODE),
                Arguments.of((Supplier<ExceptionMetier>) SiteIntrouvable::new, SiteIntrouvable.CODE),
                Arguments.of((Supplier<ExceptionMetier>) TransitionInvalide::new, TransitionInvalide.CODE),
                Arguments.of((Supplier<ExceptionMetier>) ValidationParLAuteur::new, ValidationParLAuteur.CODE));
    }
}
