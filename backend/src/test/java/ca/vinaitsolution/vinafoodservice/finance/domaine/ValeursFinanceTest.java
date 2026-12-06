package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ChargeInterne;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ApprobationParLAuteur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransfertIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Itineraire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NumeroTransfert;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionFinance;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilApprobation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TypeChargeInterneId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Valorisation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.LE;
import static ca.vinaitsolution.vinafoodservice.finance.doublure.FinanceFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Valeurs, exceptions, charge interne et paramètres du module finance (VF-23, EF-54). */
class ValeursFinanceTest {

    @Test
    void doitRefuserUnItineraireDontLeBeneficiaireEstLEmetteur() {
        // Arrange
        SiteId site = FinanceFabrique.site();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Itineraire(site, site))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("siteBeneficiaireId", Itineraire.MEME_SITE));
    }

    @Test
    void doitAccepterUnItineraireEntreDeuxSites() {
        // Arrange
        SiteId emetteur = FinanceFabrique.site();
        SiteId beneficiaire = FinanceFabrique.site();

        // Act
        Itineraire itineraire = new Itineraire(emetteur, beneficiaire);

        // Assert
        assertThat(itineraire.emetteur()).isEqualTo(emetteur);
        assertThat(itineraire.beneficiaire()).isEqualTo(beneficiaire);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void doitRefuserUnMotifVide(String saisi) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Motif(saisi))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("motif", Motif.MOTIF_INVALIDE));
    }

    @Test
    void doitRefuserUnMotifTropLong() {
        // Arrange
        String saisi = "x".repeat(Motif.LONGUEUR_MAX + 1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Motif(saisi));
    }

    @Test
    void doitRetrancherLesBlancsDuMotif() {
        // Arrange
        String saisi = "  " + "x".repeat(Motif.LONGUEUR_MAX) + " ";

        // Act
        Motif motif = new Motif(saisi);

        // Assert
        assertThat(motif.valeur()).hasSize(Motif.LONGUEUR_MAX);
    }

    @Test
    void doitReconnaitreLaNatureSaisieEtSonEffetSurLInventaire() {
        // Act
        NatureTransfert nature = NatureTransfert.depuis(Optional.of("PRODUCTION_CENTRALISEE"));

        // Assert
        assertThat(nature).isEqualTo(NatureTransfert.PRODUCTION_CENTRALISEE);
        assertThat(nature.toucheLInventaire()).isFalse();
        assertThat(NatureTransfert.DENREES.toucheLInventaire()).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "denrees", "AUTRE"})
    void doitRefuserUneNatureInconnue(String saisie) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> NatureTransfert.depuis(Optional.of(saisie)))
                .extracting(ValidationEchouee::erreurs).asList().containsExactly(new ErreurChamp("nature", NatureTransfert.NATURE_INVALIDE));
    }

    @Test
    void doitRefuserUneNatureAbsente() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> NatureTransfert.depuis(Optional.empty()));
    }

    @Test
    void doitNumeroterLesTransfertsParAnneeSurQuatreChiffres() {
        // Act
        NumeroTransfert numero = NumeroTransfert.de(2026, 42);

        // Assert
        assertThat(numero.valeur()).isEqualTo("T-2026-0042");
    }

    @Test
    void doitCoderChaquePermissionDuModule() {
        // Act
        Stream<String> codes = Stream.of(PermissionFinance.values()).map(PermissionFinance::code);

        // Assert
        assertThat(codes).containsExactly("finance.lire", "finance.transferer", "finance.approuver", "finance.parametrer");
    }

    @ParameterizedTest
    @CsvSource({"1,false,true", "0.001,false,true", "1000000,false,true", "0,false,false", "0,true,true", "-1,true,false",
        "1000000.001,true,false", "1.0001,true,false", "2.5000,false,true"})
    void doitBornerLesQuantites(String valeur, boolean nulleAdmise, boolean attendu) {
        // Act
        boolean valide = Quantite.estValide(new BigDecimal(valeur), nulleAdmise);

        // Assert
        assertThat(valide).isEqualTo(attendu);
    }

    @Test
    void doitArrondirLaValeurAuCentEtValoriserUneAutreQuantite() {
        // Act
        Valorisation valorisation = Valorisation.de(q("3"), q("1.335"));

        // Assert
        assertThat(valorisation.valeur()).isEqualByComparingTo("4.01").hasScaleOf(Valorisation.DECIMALES_MONTANT);
        assertThat(valorisation.coutUnitaire()).isEqualByComparingTo("1.335");
        assertThat(valorisation.valeurDe(q("2"))).isEqualByComparingTo("2.67");
    }

    @Test
    void doitRecevoirUneLigneEtEnCalculerLEcartEtLaValeurRecue() {
        // Arrange
        LigneTransfert ligne = FinanceFabrique.ligne(1, "5", "1.80");

        // Act
        LigneTransfert recue = ligne.recevoir(new Quantite(q("4")));

        // Assert
        assertThat(recue.ecart()).isEqualByComparingTo("-1");
        assertThat(recue.valeurRecue()).isEqualByComparingTo("7.20");
        assertThat(ligne.ecart()).isEqualByComparingTo("0");
        assertThat(ligne.valeurRecue()).isEqualByComparingTo("0.00");
    }

    @Test
    void doitFigerLaValorisationDUneLigne() {
        // Arrange
        LigneTransfert ligne = FinanceFabrique.ligne(2, "5", "1.80");
        Valorisation figee = Valorisation.de(q("5"), q("2"));

        // Act
        LigneTransfert valorisee = ligne.valoriser(figee);

        // Assert
        assertThat(valorisee.valorisation()).isEqualTo(figee);
        assertThat(valorisee.rang()).isEqualTo(2);
        assertThat(valorisee.objet()).isEqualTo(ligne.objet());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-0.01", "10000000.01", "1.001"})
    void doitRefuserUnSeuilHorsBornes(String montant) {
        // Arrange
        Optional<BigDecimal> saisi = Optional.of(new BigDecimal(montant));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SeuilApprobation(saisi))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("seuilApprobation", SeuilApprobation.SEUIL_INVALIDE));
    }

    @Test
    void doitExigerLApprobationAuDelaDuSeuilSeulement() {
        // Arrange
        SeuilApprobation seuil = FinanceFabrique.seuil("500");

        // Act
        boolean depasse = seuil.estDepassePar(q("500.01"));

        // Assert
        assertThat(depasse).isTrue();
        assertThat(seuil.estDepassePar(q("500"))).isFalse();
        assertThat(SeuilApprobation.AUCUN.estDepassePar(q("1000000"))).isFalse();
        assertThat(new SeuilApprobation(Optional.of(q("10000000"))).montant()).isPresent();
        assertThat(new SeuilApprobation(Optional.of(q("0"))).estDepassePar(q("0.01"))).isTrue();
    }

    @Test
    void doitImputerUneChargeInterneAuBeneficiaire() {
        // Arrange
        Itineraire itineraire = FinanceFabrique.itineraire();
        ChargeInterne.Imputation imputation = new ChargeInterne.Imputation(itineraire.beneficiaire(), itineraire.emetteur(),
                new TypeChargeInterneId(UUID.randomUUID()));

        // Act
        ChargeInterne charge = new ChargeInterne(new ChargeInterneId(UUID.randomUUID()), FinanceFabrique.locataire(),
                new TransfertId(UUID.randomUUID()), imputation, q("0"), new Acte(CHEF, LE));

        // Assert
        assertThat(charge.imputation().site()).isEqualTo(itineraire.beneficiaire());
        assertThat(charge.montant()).isZero();
    }

    @Test
    void doitRefuserUneChargeInterneNegative() {
        // Arrange
        Itineraire itineraire = FinanceFabrique.itineraire();
        ChargeInterne.Imputation imputation = new ChargeInterne.Imputation(itineraire.beneficiaire(), itineraire.emetteur(),
                new TypeChargeInterneId(UUID.randomUUID()));
        LocataireId locataire = FinanceFabrique.locataire();
        TransfertId transfert = new TransfertId(UUID.randomUUID());
        ChargeInterneId id = new ChargeInterneId(UUID.randomUUID());
        Acte acte = new Acte(CHEF, LE);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ChargeInterne(id, locataire, transfert, imputation, q("-0.01"), acte));
    }

    @Test
    void doitPartirDesParametresParDefautPuisRemplacerLeSeuil() {
        // Arrange
        LocataireId locataire = FinanceFabrique.locataire();
        ParametresFinance parametres = ParametresFinance.parDefaut(locataire);

        // Act
        parametres.remplacer(FinanceFabrique.seuil("500"), FinanceFabrique.modification(0, CHEF));

        // Assert
        assertThat(parametres.locataire()).isEqualTo(locataire);
        assertThat(parametres.seuil().montant()).contains(q("500"));
        assertThat(parametres.revision().version().numero()).isEqualTo(1);
        assertThat(parametres.revision().auteur()).contains(CHEF);
    }

    @Test
    void doitCoderEtClasserChaqueExceptionDuModule() {
        // Arrange
        Stream<Supplier<ExceptionMetier>> fabriques = Stream.of(TransfertIntrouvable::new, SiteIntrouvable::new,
                TransitionInvalide::new, ApprobationParLAuteur::new);

        // Act
        Stream<ExceptionMetier> exceptions = fabriques.map(Supplier::get);

        // Assert
        assertThat(exceptions).satisfiesExactly(
                introuvable -> assertThat(introuvable).isInstanceOf(RessourceIntrouvable.class)
                        .extracting(ExceptionMetier::code).isEqualTo(TransfertIntrouvable.CODE),
                site -> assertThat(site).isInstanceOf(RessourceIntrouvable.class).extracting(ExceptionMetier::code)
                        .isEqualTo(SiteIntrouvable.CODE),
                transition -> assertThat(transition).isInstanceOf(ConflitMetier.class).extracting(ExceptionMetier::code)
                        .isEqualTo(TransitionInvalide.CODE),
                auteur -> assertThat(auteur).isInstanceOf(ConflitMetier.class).extracting(ExceptionMetier::code)
                        .isEqualTo(ApprobationParLAuteur.CODE));
    }
}
