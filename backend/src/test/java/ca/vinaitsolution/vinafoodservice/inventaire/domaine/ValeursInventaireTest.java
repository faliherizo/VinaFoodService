package ca.vinaitsolution.vinafoodservice.inventaire.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.FamilleMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MotifId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RoleReference;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.q;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class ValeursInventaireTest {

    private static final UniteId KG = new UniteId(UUID.randomUUID());
    private static final UniteId SAC = new UniteId(UUID.randomUUID());
    private static final ConversionsDenree CONVERSIONS = new ConversionsDenree(KG, Map.of(SAC.valeur(), q("2.26796")));

    @ParameterizedTest
    @CsvSource({"ENTREE,1,true", "ENTREE,-1,false", "PERTE,-1,true", "PERTE,1,false", "SORTIE_PRODUCTION,0,false",
            "AJUSTEMENT,-2,true", "AJUSTEMENT,0,false", "TRANSFERT,3,true"})
    void doitImposerLeSigneDeLaNature(NatureMouvement nature, String quantite, boolean admise) {
        // Arrange
        BigDecimal valeur = q(quantite);

        // Act
        boolean resultat = nature.admet(valeur);

        // Assert
        assertThat(resultat).isEqualTo(admise);
    }

    @ParameterizedTest
    @CsvSource({"ENTREE,5,ENTREE,true", "TRANSFERT,5,ENTREE,true", "TRANSFERT,-5,UTILISATION,false", "PERTE,-5,UTILISATION,false",
            "SORTIE_TRAITEUR,-5,UTILISATION,false", "AJUSTEMENT,5,CORRECTION,false"})
    void doitClasserLaNatureAuBilan(NatureMouvement nature, String quantite, FamilleMouvement famille, boolean coutEntrant) {
        // Arrange
        BigDecimal valeur = q(quantite);

        // Act
        FamilleMouvement resultat = nature.famille(valeur);

        // Assert
        assertThat(resultat).isEqualTo(famille);
        assertThat(nature.porteUnCoutEntrant(valeur)).isEqualTo(coutEntrant);
    }

    @Test
    void doitRetirerUnCommentaireBlanc() {
        // Arrange
        MotifId motif = new MotifId(UUID.randomUUID());

        // Act
        Motif blanc = new Motif(motif, Optional.of("   "));

        // Assert
        assertThat(blanc.commentaire()).isEmpty();
    }

    @Test
    void doitGarderUnCommentaireUtileSansSesEspaces() {
        // Arrange
        MotifId motif = new MotifId(UUID.randomUUID());

        // Act
        Motif utile = new Motif(motif, Optional.of("  Bris au déchargement "));

        // Assert
        assertThat(utile.commentaire()).contains("Bris au déchargement");
    }

    @Test
    void doitRefuserUnCommentaireDePlusDe500Caracteres() {
        // Arrange
        Optional<String> commentaire = Optional.of("x".repeat(Motif.COMMENTAIRE_MAX + 1));
        MotifId motif = new MotifId(UUID.randomUUID());

        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class, () -> new Motif(motif, commentaire));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("commentaire", Motif.COMMENTAIRE_TROP_LONG));
    }

    @Test
    void doitAccepterUnCommentaireDe500Caracteres() {
        // Arrange
        String commentaire = "x".repeat(Motif.COMMENTAIRE_MAX);

        // Act
        Motif motif = new Motif(new MotifId(UUID.randomUUID()), Optional.of(commentaire));

        // Assert
        assertThat(motif.commentaire()).contains(commentaire);
    }

    @ParameterizedTest
    @CsvSource({"2.5,true", "-2.5,true", "0,false", "1.2345,false", "1000000,true", "1000000.001,false", "2.5000,true"})
    void doitBornerLaQuantiteDUnAjustement(String quantite, boolean ajustement) {
        // Arrange
        Optional<BigDecimal> valeur = Optional.of(q(quantite));

        // Act
        boolean estAjustement = BornesQuantite.estAjustement(valeur);

        // Assert
        assertThat(estAjustement).isEqualTo(ajustement);
    }

    @ParameterizedTest
    @CsvSource({"2.5,true", "-2.5,false", "0,true", "1.2345,false", "1000000,true", "1000000.001,false", "2.5000,true"})
    void doitBornerLaQuantiteDUnComptage(String quantite, boolean comptage) {
        // Arrange
        Optional<BigDecimal> valeur = Optional.of(q(quantite));

        // Act
        boolean estComptage = BornesQuantite.estComptage(valeur);

        // Assert
        assertThat(estComptage).isEqualTo(comptage);
    }

    @Test
    void doitRefuserUnAjustementSansQuantite() {
        // Act
        boolean estAjustement = BornesQuantite.estAjustement(Optional.empty());

        // Assert
        assertThat(estAjustement).isFalse();
    }

    @Test
    void doitRefuserUnComptageSansQuantite() {
        // Act
        boolean estComptage = BornesQuantite.estComptage(Optional.empty());

        // Assert
        assertThat(estComptage).isFalse();
    }

    @Test
    void doitGarderUneQuantiteDejaDansLUnitePrincipale() {
        // Act
        Optional<BigDecimal> principale = CONVERSIONS.enUnitePrincipale(q("4.5"), KG);

        // Assert
        assertThat(principale).contains(q("4.5"));
        assertThat(CONVERSIONS.unites()).containsExactly(KG.valeur(), SAC.valeur());
    }

    @Test
    void doitConvertirVersLUnitePrincipaleEnArrondissantATroisDecimales() {
        // Act
        Optional<BigDecimal> sacs = CONVERSIONS.enUnitePrincipale(q("2"), SAC);

        // Assert
        assertThat(sacs).contains(q("4.536"));
    }

    @Test
    void doitRefuserDeConvertirUneUniteSansFacteur() {
        // Arrange
        UniteId inconnue = new UniteId(UUID.randomUUID());

        // Act
        Optional<BigDecimal> impossible = CONVERSIONS.enUnitePrincipale(q("2"), inconnue);

        // Assert
        assertThat(impossible).isEmpty();
    }

    @Test
    void doitCalculerLeCoutMoyenPondereDUnePositionPositive() {
        // Arrange
        Position position = new Position(q("3"), q("10"), Optional.of(q("4")));

        // Act
        BigDecimal cout = position.coutMoyen();

        // Assert
        assertThat(cout).isEqualByComparingTo("3.333333");
        assertThat(cout.scale()).isEqualTo(Position.DECIMALES_COUT);
    }

    @Test
    void doitPrendreUnCoutNulQuandLaValeurDUnePositionPositiveEstNegative() {
        // Arrange
        Position position = new Position(q("2"), q("-1"), Optional.empty());

        // Act
        BigDecimal cout = position.coutMoyen();

        // Assert
        assertThat(cout).isEqualByComparingTo("0");
    }

    @Test
    void doitPrendreLeDernierCoutEntrantQuandLaPositionNEstPasPositive() {
        // Arrange
        Position negative = new Position(q("-2"), q("-3"), Optional.of(q("1.5")));

        // Act
        BigDecimal cout = negative.coutMoyen();

        // Assert
        assertThat(cout).isEqualByComparingTo("1.5");
    }

    @Test
    void doitPrendreUnCoutNulPourUnePositionVideSansEntree() {
        // Act
        BigDecimal cout = Position.VIDE.coutMoyen();

        // Assert
        assertThat(cout).isEqualByComparingTo("0");
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 101, -5})
    void doitRefuserUnSeuilHorsDeUnACent(int pourcentage) {
        // Act
        ValidationEchouee erreur = catchThrowableOfType(ValidationEchouee.class, () -> new SeuilEcart(pourcentage));

        // Assert
        assertThat(erreur.erreurs()).containsExactly(new ErreurChamp("seuilEcart", SeuilEcart.SEUIL_INVALIDE));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 100})
    void doitAccepterLesBornesDuSeuil(int pourcentage) {
        // Act
        SeuilEcart seuil = new SeuilEcart(pourcentage);

        // Assert
        assertThat(seuil.pourcentage()).isEqualTo(pourcentage);
    }

    @ParameterizedTest
    @CsvSource({"9,10,-10.0,false", "8.9,10,-11.0,true", "11.5,10,15.0,true", "10,-4,350.0,true"})
    void doitMesurerUnEcartEtSonPourcentage(String compte, String theorique, String pourcentage, boolean horsSeuil) {
        // Arrange
        Ecart ecart = new Ecart(q(compte), q(theorique));

        // Act
        Optional<BigDecimal> pct = ecart.pourcentage();

        // Assert
        assertThat(pct).get().isEqualTo(q(pourcentage));
        assertThat(ecart.estHorsSeuil(SeuilEcart.PAR_DEFAUT)).isEqualTo(horsSeuil);
        assertThat(ecart.quantite()).isEqualByComparingTo(q(compte).subtract(q(theorique)));
    }

    @Test
    void doitTenirToutCompteNonNulSurUnTheoriqueNulPourHorsSeuil() {
        // Arrange
        Ecart compteSurRien = new Ecart(q("2"), BigDecimal.ZERO);

        // Act
        boolean horsSeuil = compteSurRien.estHorsSeuil(SeuilEcart.PAR_DEFAUT);

        // Assert
        assertThat(horsSeuil).isTrue();
        assertThat(compteSurRien.pourcentage()).isEmpty();
    }

    @Test
    void doitTenirUnCompteNulSurUnTheoriqueNulDansLeSeuil() {
        // Arrange
        Ecart rienSurRien = new Ecart(BigDecimal.ZERO, BigDecimal.ZERO);

        // Act
        boolean horsSeuil = rienSurRien.estHorsSeuil(SeuilEcart.PAR_DEFAUT);

        // Assert
        assertThat(horsSeuil).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"LIRE,inventaire.lire", "ECRIRE,inventaire.ecrire", "CONFIGURER,inventaire.configurer"})
    void doitPublierLeCodeDeChaquePermission(PermissionInventaire permission, String attendu) {
        // Act
        String code = permission.code();

        // Assert
        assertThat(code).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource({"MOTIFS_AJUSTEMENT,inventaire.motifs-ajustement", "PERIODICITES,inventaire.periodicites", "UNITES,catalogue.unites"})
    void doitPublierLeCodeDeChaqueRoleDeReferentiel(RoleReference role, String attendu) {
        // Act
        String code = role.code();

        // Assert
        assertThat(code).isEqualTo(attendu);
    }
}
