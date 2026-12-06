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
    void doitRetirerUnCommentaireBlancEtGarderUnCommentaireUtile() {
        // Arrange
        MotifId motif = new MotifId(UUID.randomUUID());

        // Act
        Motif blanc = new Motif(motif, Optional.of("   "));
        Motif utile = new Motif(motif, Optional.of("  Bris au déchargement "));

        // Assert
        assertThat(blanc.commentaire()).isEmpty();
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
    @CsvSource({"2.5,true,true", "-2.5,true,false", "0,false,true", "1.2345,false,false", "1000000,true,true",
            "1000000.001,false,false", "2.5000,true,true"})
    void doitBornerLesQuantites(String quantite, boolean ajustement, boolean comptage) {
        // Arrange
        Optional<BigDecimal> valeur = Optional.of(q(quantite));

        // Act
        boolean estAjustement = BornesQuantite.estAjustement(valeur);
        boolean estComptage = BornesQuantite.estComptage(valeur);

        // Assert
        assertThat(estAjustement).isEqualTo(ajustement);
        assertThat(estComptage).isEqualTo(comptage);
    }

    @Test
    void doitRefuserUneQuantiteAbsente() {
        // Act & Assert
        assertThat(BornesQuantite.estAjustement(Optional.empty())).isFalse();
        assertThat(BornesQuantite.estComptage(Optional.empty())).isFalse();
    }

    @Test
    void doitConvertirVersLUnitePrincipaleEnArrondissantATroisDecimales() {
        // Arrange
        UniteId kg = new UniteId(UUID.randomUUID());
        UniteId sac = new UniteId(UUID.randomUUID());
        UniteId inconnue = new UniteId(UUID.randomUUID());
        ConversionsDenree conversions = new ConversionsDenree(kg, Map.of(sac.valeur(), q("2.26796")));

        // Act
        Optional<BigDecimal> principale = conversions.enUnitePrincipale(q("4.5"), kg);
        Optional<BigDecimal> sacs = conversions.enUnitePrincipale(q("2"), sac);
        Optional<BigDecimal> impossible = conversions.enUnitePrincipale(q("2"), inconnue);

        // Assert
        assertThat(principale).contains(q("4.5"));
        assertThat(sacs).contains(q("4.536"));
        assertThat(impossible).isEmpty();
        assertThat(conversions.unites()).containsExactly(kg.valeur(), sac.valeur());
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

        // Act & Assert
        assertThat(position.coutMoyen()).isEqualByComparingTo("0");
    }

    @Test
    void doitPrendreLeDernierCoutEntrantQuandLaPositionNEstPasPositive() {
        // Arrange
        Position negative = new Position(q("-2"), q("-3"), Optional.of(q("1.5")));

        // Act & Assert
        assertThat(negative.coutMoyen()).isEqualByComparingTo("1.5");
        assertThat(Position.VIDE.coutMoyen()).isEqualByComparingTo("0");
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
        Ecart rienSurRien = new Ecart(BigDecimal.ZERO, BigDecimal.ZERO);

        // Act & Assert
        assertThat(compteSurRien.pourcentage()).isEmpty();
        assertThat(compteSurRien.estHorsSeuil(SeuilEcart.PAR_DEFAUT)).isTrue();
        assertThat(rienSurRien.estHorsSeuil(SeuilEcart.PAR_DEFAUT)).isFalse();
    }

    @Test
    void doitPublierLesCodesDesPermissionsEtDesRoles() {
        // Act & Assert
        assertThat(PermissionInventaire.LIRE.code()).isEqualTo("inventaire.lire");
        assertThat(PermissionInventaire.ECRIRE.code()).isEqualTo("inventaire.ecrire");
        assertThat(PermissionInventaire.CONFIGURER.code()).isEqualTo("inventaire.configurer");
        assertThat(RoleReference.MOTIFS_AJUSTEMENT.code()).isEqualTo("inventaire.motifs-ajustement");
        assertThat(RoleReference.PERIODICITES.code()).isEqualTo("inventaire.periodicites");
        assertThat(RoleReference.UNITES.code()).isEqualTo("catalogue.unites");
    }
}
