package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.TauxChange;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.Conversion;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceTaux;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxChangeId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Devise de tenue, taux de change datés et conversion des pièces (VF-44, EF-43, EF-51 ; ADR 0172). */
class DevisesTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final Devise USD = new Devise("USD");
    private static final Devise EUR = new Devise("EUR");
    private static final LocalDate MARS = LocalDate.of(2026, 3, 1);
    private static final Instant LE = Instant.parse("2026-03-01T14:00:00Z");
    private static final Acte ADMIN = new Acte(new Acteur("admin@exemple.test"), LE);
    private static final TauxChange.Contexte CONTEXTE = new TauxChange.Contexte(Devise.CAD, SourceTaux.SAISIE, ADMIN);

    private static TauxChange taux(Devise devise, LocalDate date, String valeur, Instant le) {
        return new TauxChange(new TauxChangeId(UUID.randomUUID()), LOCATAIRE, devise, date, new BigDecimal(valeur),
                new TauxChange.Origine(SourceTaux.SAISIE, new Acte(ADMIN.par(), le)));
    }

    private static TauxChange.Saisie saisie(String devise, LocalDate date, String taux) {
        return new TauxChange.Saisie(Optional.ofNullable(devise), Optional.ofNullable(date), Optional.ofNullable(taux).map(BigDecimal::new));
    }

    @Test
    void doitAjouterUnTauxSaisiVersLaDeviseDeTenue() {
        // Arrange
        TauxChangeId id = new TauxChangeId(UUID.randomUUID());

        // Act
        TauxChange ajoute = TauxChange.ajouter(id, LOCATAIRE, saisie("USD", MARS, "1.3456789012"), CONTEXTE);

        // Assert
        assertThat(ajoute.id()).isEqualTo(id);
        assertThat(ajoute.locataire()).isEqualTo(LOCATAIRE);
        assertThat(ajoute.devise()).isEqualTo(USD);
        assertThat(ajoute.dateEffet()).isEqualTo(MARS);
        assertThat(ajoute.taux()).isEqualByComparingTo("1.3456789012");
        assertThat(ajoute.origine()).isEqualTo(new TauxChange.Origine(SourceTaux.SAISIE, ADMIN));
        assertThat(ajoute.vers(Devise.CAD)).isEqualTo(new TauxApplique(USD, Devise.CAD, MARS, new BigDecimal("1.3456789012")));
    }

    @Test
    void doitRendreToutesLesErreursDUneSaisieDeTauxEnsemble() {
        // Arrange
        List<TauxChange.Saisie> saisies = List.of(saisie("usd", null, "0"), saisie(null, MARS, null));

        // Act
        List<Throwable> refus = saisies.stream().map(saisie -> catchThrowable(() -> TauxChange.ajouter(
                new TauxChangeId(UUID.randomUUID()), LOCATAIRE, saisie, CONTEXTE))).toList();

        // Assert
        assertThat(refus.getFirst()).isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs()).containsExactly(
                new ErreurChamp("devise", Devise.INVALIDE), new ErreurChamp("dateEffet", TauxChange.DATE_REQUISE),
                new ErreurChamp("taux", TauxChange.TAUX_INVALIDE)));
        assertThat(refus.getLast()).isInstanceOfSatisfying(ValidationEchouee.class, erreur -> assertThat(erreur.erreurs()).containsExactly(
                new ErreurChamp("devise", Devise.INVALIDE), new ErreurChamp("taux", TauxChange.TAUX_INVALIDE)));
    }

    @Test
    void doitRefuserUnTauxDeLaDeviseDeTenue() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> TauxChange.ajouter(new TauxChangeId(UUID.randomUUID()),
                LOCATAIRE, saisie("CAD", MARS, "1"), CONTEXTE)).extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("devise", TauxChange.DEVISE_TENUE));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "0", "1000000.0000000001", "1000001", "1.12345678901"})
    void doitRefuserUnTauxHorsBornes(String taux) {
        // Act
        boolean valide = TauxChange.estTauxValide(new BigDecimal(taux));

        // Assert
        assertThat(valide).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.0000000001", "1", "1000000", "1.3500000000000"})
    void doitAccepterUnTauxDansLesBornes(String taux) {
        // Act
        boolean valide = TauxChange.estTauxValide(new BigDecimal(taux));

        // Assert
        assertThat(valide).isTrue();
    }

    @Test
    void doitRetenirLeTauxDeLaDateDEffetLaPlusRecenteSansDepasserLeJourEtLeDernierAjouteADateEgale() {
        // Arrange
        TauxChange fevrier = taux(USD, MARS.minusMonths(1), "1.30", LE);
        TauxChange mars = taux(USD, MARS, "1.35", LE);
        TauxChange marsCorrige = taux(USD, MARS, "1.36", LE.plusSeconds(1));
        TauxChange avril = taux(USD, MARS.plusMonths(1), "1.40", LE);
        TauxChange euro = taux(EUR, MARS.plusDays(1), "1.50", LE);
        List<TauxChange> candidats = List.of(fevrier, marsCorrige, mars, avril, euro);

        // Act
        Optional<TauxChange> enVigueur = TauxChange.enVigueur(candidats, USD, MARS.plusDays(9));

        // Assert
        assertThat(enVigueur).contains(marsCorrige);
        assertThat(TauxChange.enVigueur(candidats, USD, MARS)).contains(marsCorrige);
        assertThat(TauxChange.enVigueur(candidats, USD, MARS.minusDays(1))).contains(fevrier);
        assertThat(TauxChange.enVigueur(candidats, USD, MARS.minusMonths(2))).isEmpty();
        assertThat(TauxChange.enVigueur(candidats, EUR, MARS)).isEmpty();
    }

    @Test
    void doitConvertirUnMontantAuCentEtUnPrixAuDixMillièmeDemiVersLeHaut() {
        // Arrange
        TauxApplique taux = new TauxApplique(USD, Devise.CAD, MARS, new BigDecimal("1.35"));

        // Act
        BigDecimal montant = Conversion.montant(new BigDecimal("0.03"), taux);

        // Assert : 0,03 × 1,35 = 0,0405 → 0,04 ; 0,01 × 1,5 = 0,015 → 0,02 ; 1,00005 → 1,0001
        assertThat(montant).isEqualByComparingTo("0.04").hasScaleOf(2);
        assertThat(Conversion.montant(new BigDecimal("0.01"), new TauxApplique(USD, Devise.CAD, MARS, new BigDecimal("1.5"))))
                .isEqualByComparingTo("0.02");
        assertThat(Conversion.prix(new BigDecimal("1.00005"), TauxApplique.identite(Devise.CAD, MARS)))
                .isEqualByComparingTo("1.0001").hasScaleOf(4);
        assertThat(Conversion.total(List.of(new BigDecimal("0.37"), new BigDecimal("0.37")),
                new TauxApplique(USD, Devise.CAD, MARS, new BigDecimal("1.3456")))).isEqualByComparingTo("1.00").hasScaleOf(2);
        assertThat(Conversion.total(List.of(), taux)).isEqualByComparingTo("0.00").hasScaleOf(2);
    }

    @Test
    void doitConvertirLePrixDUneLigneEtrangereEtLaisserUneLigneDansLaDeviseDeTenue() {
        // Arrange
        LigneFacture ligne = new LigneFacture(new DenreeId(UUID.randomUUID()), "Poulet", new BigDecimal("2"), new BigDecimal("10"));
        TauxApplique taux = new TauxApplique(USD, Devise.CAD, MARS, new BigDecimal("1.3456"));

        // Act
        LigneFacture convertie = Conversion.ligne(ligne, taux);

        // Assert
        assertThat(convertie.prix()).isEqualByComparingTo("13.4560");
        assertThat(convertie.quantite()).isEqualTo(ligne.quantite());
        assertThat(convertie.denree()).isEqualTo(ligne.denree());
        assertThat(convertie.designation()).isEqualTo(ligne.designation());
        assertThat(Conversion.ligne(ligne, TauxApplique.identite(Devise.CAD, MARS))).isSameAs(ligne);
    }

    @Test
    void doitPorterUnTauxStrictementPositifEtSavoirSIlConvertit() {
        // Act
        Throwable nul = catchThrowable(() -> new TauxApplique(USD, Devise.CAD, MARS, BigDecimal.ZERO));

        // Assert
        assertThat(nul).isInstanceOf(IllegalArgumentException.class);
        assertThat(TauxApplique.identite(USD, MARS)).isEqualTo(new TauxApplique(USD, USD, MARS, BigDecimal.ONE));
        assertThat(TauxApplique.identite(USD, MARS).estConversion()).isFalse();
        assertThat(new TauxApplique(USD, Devise.CAD, MARS, BigDecimal.ONE).estConversion()).isTrue();
    }

    @Test
    void doitTenirEnCadParDefautEtChangerLaDeviseDeTenueTantQueLeTenantNAAucunePiece() {
        // Arrange
        ParametresFinance parametres = ParametresFinance.parDefaut(LOCATAIRE);
        Devise tenueParDefaut = parametres.deviseTenue();

        // Act
        parametres.remplacer(new ParametresFinance.Reglages(SeuilApprobation.AUCUN, USD), false,
                new Modification(VersionAgregat.INITIALE, ADMIN.par(), LE));

        // Assert
        assertThat(tenueParDefaut).isEqualTo(Devise.CAD);
        assertThat(parametres.deviseTenue()).isEqualTo(USD);
        assertThat(parametres.revision().version()).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitFigerLaDeviseDeTenueDesQueLeTenantAUnePieceMaisGarderLeSeuilModifiable() {
        // Arrange
        ParametresFinance parametres = ParametresFinance.parDefaut(LOCATAIRE);
        SeuilApprobation seuil = new SeuilApprobation(Optional.of(new BigDecimal("500")));

        // Act
        parametres.remplacer(new ParametresFinance.Reglages(seuil, Devise.CAD), true, new Modification(VersionAgregat.INITIALE, ADMIN.par(), LE));

        // Assert
        assertThat(parametres.seuil()).isEqualTo(seuil);
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> parametres.remplacer(new ParametresFinance.Reglages(seuil, USD),
                true, new Modification(new VersionAgregat(1), ADMIN.par(), LE))).extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("deviseTenue", ParametresFinance.DEVISE_FIGEE));
        assertThat(parametres.deviseTenue()).isEqualTo(Devise.CAD);
        assertThat(parametres.revision().version()).isEqualTo(new VersionAgregat(1));
    }
}
