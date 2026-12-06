package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.service.LecteurCsv;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ErreurLecture;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneLue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TableauLu;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Contrôle d'un fichier CSV aux frontières (VF-03, CA-1 et CA-2 ; ADR 0112) : fichier refusé entier, ou lignes lues une à une. */
class LecteurCsvTest {

    private static final List<String> COLONNES = List.of("code_produit", "prix");
    private static final String FORMULE = "integration.ligne.formule";

    @Test
    void doitLireLesLignesDeDonneesAvecLeurNumeroDansLeFichier() {
        // Arrange
        byte[] contenu = utf8("code_produit;prix\r\nDN-1;4,50\n\n  \nDN-2 ; 12\n");

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).containsExactly(new LigneLue(2, List.of("DN-1", "4,50"), Optional.empty()),
                new LigneLue(5, List.of("DN-2", "12"), Optional.empty()));
    }

    @Test
    void doitPrendreLaVirguleQuandLEnTeteEnEstSepare() {
        // Arrange
        byte[] contenu = utf8(" Code_Produit , PRIX \nDN-1,4.5");

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).containsExactly(new LigneLue(2, List.of("DN-1", "4.5"), Optional.empty()));
    }

    @Test
    void doitRetirerLaMarqueDOrdreDesOctets() {
        // Arrange
        byte[] contenu = utf8("﻿code_produit;prix\nDN-1;4");

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).extracting(LigneLue::valeurs).containsExactly(List.of("DN-1", "4"));
    }

    @Test
    void doitLireUnChampCiteAvecSonSeparateurEtSesGuillemetsDoubles() {
        // Arrange
        byte[] contenu = utf8("code_produit;prix\n\"DN;\"\"1\"\"\";\"4,5\"");

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).extracting(LigneLue::valeurs).containsExactly(List.of("DN;\"1\"", "4,5"));
    }

    @Test
    void doitSignalerUnGuillemetNonFermeSansArreterLaLecture() {
        // Arrange
        byte[] contenu = utf8("code_produit;prix\n\"DN-1;4\nDN-2;5");

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).containsExactly(
                new LigneLue(2, List.of(), Optional.of(new ErreurLecture(Optional.empty(), "integration.ligne.guillemets"))),
                new LigneLue(3, List.of("DN-2", "5"), Optional.empty()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"DN-1", "DN-1;4;9", "DN-1,4"})
    void doitSignalerUnNombreDeColonnesInattendu(String ligne) {
        // Arrange
        byte[] contenu = utf8("code_produit;prix\n" + ligne);

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).containsExactly(
                new LigneLue(2, List.of(), Optional.of(new ErreurLecture(Optional.empty(), "integration.ligne.colonnes"))));
    }

    @ParameterizedTest
    @ValueSource(strings = {"4\u0000", "4\u0001", "4\u001F", "4\u007F", "4\r5"})
    void doitRefuserUnCaractereDeControleDansLaColonneOuIlApparait(String prix) {
        // Arrange
        byte[] contenu = utf8("code_produit;prix\nDN-1;" + prix);

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).singleElement().extracting(LigneLue::erreur)
                .isEqualTo(Optional.of(new ErreurLecture(Optional.of("prix"), "integration.ligne.caractere-interdit")));
    }

    @Test
    void doitRemplacerLesCaracteresDeControleDUneLigneRefuseePourQueLeRapportSoitEnregistrable() {
        // Arrange
        byte[] contenu = utf8("code_produit;prix\nDN\u00001;4\u007F\n\r4;=1\u0000");

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).containsExactly(
                new LigneLue(2, List.of("DN\uFFFD1", "4\uFFFD"),
                        Optional.of(new ErreurLecture(Optional.of("code_produit"), "integration.ligne.caractere-interdit"))),
                new LigneLue(3, List.of("\uFFFD4", "=1\uFFFD"), Optional.of(new ErreurLecture(Optional.of("code_produit"), FORMULE))));
    }

    @Test
    void doitAdmettreUneTabulationAuMilieuDUneValeurEtUnEnTeteCite() {
        // Arrange
        byte[] contenu = utf8("\"code_produit\";\"prix\"\nDN 1\tA;4");

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).containsExactly(new LigneLue(2, List.of("DN 1\tA", "4"), Optional.empty()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"=1+1", "+1", "-1", "@SOMME(A1)", "  =1", "\t4", "|cmd", "\uFF1D1+1"})
    void doitRefuserUneFormuleDansLaColonneOuElleApparait(String prix) {
        // Arrange
        byte[] contenu = utf8("code_produit;prix\nDN-1;" + prix);

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).containsExactly(
                new LigneLue(2, List.of("DN-1", prix), Optional.of(new ErreurLecture(Optional.of("prix"), FORMULE))));
    }

    @Test
    void doitSignalerLaPremiereColonneQuiCommenceParUneFormule() {
        // Arrange
        byte[] contenu = utf8("code_produit;prix\n=DN;=4");

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).singleElement().extracting(LigneLue::erreur)
                .isEqualTo(Optional.of(new ErreurLecture(Optional.of("code_produit"), FORMULE)));
    }

    @Test
    void doitLireDesValeursVidesOuBlanchesSansLesPrendrePourDesFormules() {
        // Arrange
        byte[] contenu = utf8("code_produit;prix\n;   ");

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).containsExactly(new LigneLue(2, List.of("", ""), Optional.empty()));
    }

    @Test
    void doitAdmettreCinqMilleLignesDeDonnees() {
        // Arrange
        byte[] contenu = fichier(5_000);

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).hasSize(5_000).last().extracting(LigneLue::numero).isEqualTo(5_001);
    }

    @Test
    void doitAdmettreUnFichierDUnMebioctet() {
        // Arrange
        byte[] contenu = deTaille(LecteurCsv.TAILLE_MAXIMALE);

        // Act
        TableauLu tableau = LecteurCsv.lire(contenu, COLONNES);

        // Assert
        assertThat(tableau.lignes()).singleElement().extracting(ligne -> ligne.valeurs().getLast()).asString().hasSizeGreaterThan(1_000_000);
    }

    @Test
    void doitRefuserUnFichierVide() {
        // Arrange
        byte[] contenu = new byte[0];

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> LecteurCsv.lire(contenu, COLONNES))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fichier", "integration.fichier.vide"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"code_produit;prix", "code_produit;prix\n", "code_produit;prix\r\n\r\n   \n"})
    void doitRefuserUnFichierSansLigneDeDonnees(String texte) {
        // Arrange
        byte[] contenu = utf8(texte);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> LecteurCsv.lire(contenu, COLONNES))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fichier", "integration.fichier.vide"));
    }

    @Test
    void doitRefuserUnFichierDePlusDUnMebioctet() {
        // Arrange
        byte[] contenu = deTaille(LecteurCsv.TAILLE_MAXIMALE + 1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> LecteurCsv.lire(contenu, COLONNES))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fichier", "integration.fichier.trop-volumineux"));
    }

    @Test
    void doitRefuserUnFichierHorsUtf8() {
        // Arrange
        byte[] contenu = "code_produit;prix\nDN-1;4 €".getBytes(StandardCharsets.ISO_8859_1);
        contenu[contenu.length - 1] = (byte) 0xE9;

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> LecteurCsv.lire(contenu, COLONNES))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fichier", "integration.fichier.encodage"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"prix;code_produit\nDN-1;4", "code_produit;prix;note\nDN-1;4;x", "code;prix\nDN-1;4", "﻿", "DN-1;4",
            "\"code_produit;prix\nDN-1;4"})
    void doitRefuserUnFichierSansLEnTeteAttendu(String texte) {
        // Arrange
        byte[] contenu = utf8(texte);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> LecteurCsv.lire(contenu, COLONNES))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fichier", "integration.fichier.entete"));
    }

    @Test
    void doitRefuserUnFichierDePlusDeCinqMilleLignesDeDonnees() {
        // Arrange
        byte[] contenu = fichier(5_001);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> LecteurCsv.lire(contenu, COLONNES))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fichier", "integration.fichier.trop-de-lignes"));
    }

    @Test
    void doitExigerLErreurDUneLigneLue() {
        // Arrange
        List<String> valeurs = List.of("DN-1");

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new LigneLue(2, valeurs, null)).withMessage("erreur");
    }

    @Test
    void doitExigerLaColonneEtLeCodeDUneErreurDeLecture() {
        // Arrange
        Optional<String> colonne = Optional.empty();

        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ErreurLecture(colonne, null)).withMessage("code");
    }

    @Test
    void doitExigerLaColonneDUneErreurDeLecture() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new ErreurLecture(null, "code")).withMessage("colonne");
    }

    private static byte[] utf8(String texte) {
        return texte.getBytes(StandardCharsets.UTF_8);
    }

    private static byte[] fichier(int lignes) {
        StringBuilder texte = new StringBuilder("code_produit;prix\n");
        Arrays.stream(new int[lignes]).forEach(ligne -> texte.append("DN-1;4\n"));
        return utf8(texte.toString());
    }

    /** Fichier d'une seule ligne de données, complété par des chiffres jusqu'à exactement {@code taille} octets. */
    private static byte[] deTaille(int taille) {
        String debut = "code_produit;prix\nDN-1;";
        return utf8(debut + "9".repeat(taille - debut.length()));
    }

    @Test
    void doitAdmettreLEnTeteAnglaisDUnGabaritEtNommerLaColonneEnFrancais() {
        // Arrange
        byte[] contenu = utf8("Product_Code;Price\nDN-1;=SOMME(A1)");

        // Act
        TableauLu tableau = LecteurCsv.lireSelonEntetes(contenu, List.of(COLONNES, List.of("product_code", "price")));

        // Assert
        assertThat(tableau.lignes()).singleElement().extracting(LigneLue::erreur)
                .isEqualTo(Optional.of(new ErreurLecture(Optional.of("prix"), FORMULE)));
    }

    @Test
    void doitRefuserUnEnTeteQuiNEstAucunDeCeuxAdmis() {
        // Arrange
        byte[] contenu = utf8("code;nom\nA;B");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> LecteurCsv.lireSelonEntetes(contenu, List.of(COLONNES, List.of("product_code", "price"))))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("fichier", "integration.fichier.entete"));
    }
}
