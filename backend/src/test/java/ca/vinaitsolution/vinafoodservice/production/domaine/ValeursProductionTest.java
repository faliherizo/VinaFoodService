package ca.vinaitsolution.vinafoodservice.production.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.EtatProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.NatureObjetPerte;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ObjetPerte;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PermissionProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.QuantitesProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Valorisation;
import ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.quantite;
import static ca.vinaitsolution.vinafoodservice.production.doublure.ProductionFabrique.quantites;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Objets valeur du module production (VF-13) : quantités, écart planifié / produit, motifs, paramètres, objets perdus. */
class ValeursProductionTest {

    @ParameterizedTest
    @CsvSource({"12.500, 12.5", "1E+2, 100", "0.000, 0", "100000, 100000"})
    void doitNormaliserUneQuantiteSansNotationScientifique(String saisie, String attendue) {
        // Act
        Quantite lue = quantite(saisie);

        // Assert
        assertThat(lue.valeur().toPlainString()).isEqualTo(attendue);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.001", "100000.001", "1.0001"})
    void doitRefuserUneQuantiteHorsBornes(String saisie) {
        // Arrange
        BigDecimal valeur = new BigDecimal(saisie);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Quantite(valeur));
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL, false", "-1, false", "100001, false", "0.0001, false", "0, true"}, nullValues = "NULL")
    void doitNommerLeChampDUneSaisieRefusee(BigDecimal saisie, boolean positive) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Quantite.lire(saisie, positive, "portions", "code.x"))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("portions", "code.x"));
    }

    @ParameterizedTest
    @CsvSource({"0, false", "2.5, true"})
    void doitLireUneSaisieAdmise(BigDecimal saisie, boolean positive) {
        // Act
        Quantite lue = Quantite.lire(saisie, positive, "portions", "code.x");

        // Assert
        assertThat(lue.valeur()).isEqualByComparingTo(saisie);
    }

    @Test
    void doitComparerEtAdditionnerSansDepasserLeMaximum() {
        // Arrange
        Quantite petite = quantite("2");
        Quantite grande = quantite("99999");

        // Act
        Quantite somme = grande.plus(petite);

        // Assert
        assertThat(somme).isEqualTo(quantite("100000"));
        assertThat(grande.depasse(petite)).isTrue();
        assertThat(petite.depasse(petite)).isFalse();
        assertThat(quantite("0").estNulle()).isTrue();
        assertThat(petite.estNulle()).isFalse();
    }

    @Test
    void doitRefuserUnServiSansProduit() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> new QuantitesProduction(quantite("10"), Optional.empty(), Optional.of(quantite("5"))))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("servie", "production.production.servie-sans-produite"));
    }

    @Test
    void doitRefuserUnServiSuperieurAuProduit() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> quantites("10", "8", "9"))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("servie", "production.production.servie-superieure"));
    }

    @ParameterizedTest
    @CsvSource(value = {"NULL, NULL, PREVU", "62, NULL, PRODUIT", "62, 62, SERVI"}, nullValues = "NULL")
    void doitDeduireLEtatDesQuantitesSaisies(String produite, String servie, EtatProduction attendu) {
        // Act
        EtatProduction etat = quantites("60", produite, servie).etat();

        // Assert
        assertThat(etat).isEqualTo(attendu);
    }

    @Test
    void doitCalculerLEcartAuDixiemeEnPourcentageDuPlanifie() {
        // Act
        Optional<BigDecimal> ecart = quantites("60", "62", null).ecartPourcentage();

        // Assert
        assertThat(ecart).contains(new BigDecimal("3.3"));
    }

    @ParameterizedTest
    @CsvSource(value = {"60, NULL", "0, 5"}, nullValues = "NULL")
    void doitNeCalculerAucunEcartSansProduitOuSurUnPlanifieNul(String planifiee, String produite) {
        // Act
        Optional<BigDecimal> ecart = quantites(planifiee, produite, null).ecartPourcentage();

        // Assert
        assertThat(ecart).isEmpty();
    }

    @ParameterizedTest
    @CsvSource(value = {"60, NULL, false", "0, 0, false", "0, 5, true", "100, 110, false", "100, 110.1, true", "100, 89, true"},
            nullValues = "NULL")
    void doitExigerUnMotifAuDelaDuSeuil(String planifiee, String produite, boolean attendu) {
        // Act
        boolean exige = quantites(planifiee, produite, null).exigeMotif(new SeuilEcart(10));

        // Assert
        assertThat(exige).isEqualTo(attendu);
    }

    @Test
    void doitRetirerLesEspacesDuMotif() {
        // Act
        Motif motif = Motif.lire("  Livraison en retard  ", "motifEcart", "code.x");

        // Assert
        assertThat(motif.valeur()).isEqualTo("Livraison en retard");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" x ", "LONG"})
    void doitRefuserUnMotifHorsBornes(String saisie) {
        // Arrange
        String motif = "LONG".equals(saisie) ? "m".repeat(201) : saisie;

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Motif.lire(motif, "motif", "code.motif"))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("motif", "code.motif"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" x "})
    void doitRefuserDeConstruireUnMotifHorsBornes(String motif) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Motif(motif));
    }

    @Test
    void doitRefuserDeConstruireUnMotifTropLong() {
        // Arrange
        String motif = "m".repeat(201);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Motif(motif));
    }

    @Test
    void doitLireUnCommentaireNettoyeOuAucun() {
        // Act
        Optional<Commentaire> commentaire = Commentaire.lire("  Bac non servi ");

        // Assert
        assertThat(commentaire).contains(new Commentaire("Bac non servi"));
        assertThat(Commentaire.lire(null)).isEmpty();
        assertThat(Commentaire.lire("   ")).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"LONG"})
    void doitRefuserUnCommentaireVideOuTropLong(String saisie) {
        // Arrange
        String commentaire = "LONG".equals(saisie) ? "c".repeat(501) : saisie;

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Commentaire(commentaire))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("commentaire", "production.perte.commentaire-invalide"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {-1, 101})
    void doitRefuserUnSeuilHorsBornes(Integer pourcentage) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SeuilEcart(pourcentage))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("seuilEcartPourcentage", "production.parametres.seuil-invalide"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 100})
    void doitAccepterUnSeuilDansSesBornes(int pourcentage) {
        // Act
        SeuilEcart seuil = new SeuilEcart(pourcentage);

        // Assert
        assertThat(seuil.pourcentage()).isEqualTo(pourcentage);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 31})
    void doitRefuserUneDureeHorsBornes(Integer jours) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new DureeConservation(jours))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("dureeConservationSurplusJours", "production.parametres.duree-invalide"));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 30})
    void doitAccepterUneDureeDansSesBornes(int jours) {
        // Act
        DureeConservation duree = new DureeConservation(jours);

        // Assert
        assertThat(duree.jours()).isEqualTo(jours);
    }

    @ParameterizedTest
    @CsvSource({"METS, METS", "DENREE, DENREE"})
    void doitLireUneNatureConnue(String saisie, NatureObjetPerte attendue) {
        // Act
        NatureObjetPerte nature = NatureObjetPerte.depuis(saisie);

        // Assert
        assertThat(nature).isEqualTo(attendue);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"mets", "PLAT"})
    void doitRefuserUneNatureInconnue(String saisie) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> NatureObjetPerte.depuis(saisie))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("objet.nature", "production.perte.nature-inconnue"));
    }

    @Test
    void doitPerdreUnMetsEnPortions() {
        // Arrange
        RecetteId recette = ProductionFabrique.recette();

        // Act
        ObjetPerte mets = ObjetPerte.mets(recette, "Pouding");

        // Assert
        assertThat(mets.recette()).contains(recette);
        assertThat(mets.unite()).isEmpty();
    }

    @Test
    void doitPerdreUneDenreeDansSonUnite() {
        // Arrange
        UniteId kilo = new UniteId(UUID.randomUUID());

        // Act
        ObjetPerte denree = ObjetPerte.denree(UUID.randomUUID(), "Tofu", kilo);

        // Assert
        assertThat(denree.recette()).isEmpty();
        assertThat(denree.unite()).contains(kilo);
    }

    @Test
    void doitRefuserUnMetsAvecUnite() {
        // Arrange
        UUID id = UUID.randomUUID();
        Optional<UniteId> unite = Optional.of(new UniteId(UUID.randomUUID()));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ObjetPerte(NatureObjetPerte.METS, id, "Pouding", unite));
    }

    @Test
    void doitRefuserUneDenreeSansUnite() {
        // Arrange
        UUID id = UUID.randomUUID();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ObjetPerte(NatureObjetPerte.DENREE, id, "Tofu", Optional.empty()));
    }

    @Test
    void doitValoriserDesPortionsAuCent() {
        // Act
        Valorisation valeur = Valorisation.dePortions(new BigDecimal("3.205"), quantite("3"), true);

        // Assert
        assertThat(valeur.montant()).isEqualTo(new BigDecimal("9.62"));
        assertThat(valeur.estPartielle()).isTrue();
    }

    @Test
    void doitRefuserUnMontantNegatif() {
        // Arrange
        BigDecimal negatif = new BigDecimal("-0.01");

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Valorisation(negatif, false));
    }

    @Test
    void doitCoderLesPermissionsDuModule() {
        // Act
        String[] codes = {PermissionProduction.LIRE.code(), PermissionProduction.ENREGISTRER.code(),
                PermissionProduction.PARAMETRER.code()};

        // Assert
        assertThat(codes).containsExactly("production.lire", "production.enregistrer", "production.parametrer");
    }
}
