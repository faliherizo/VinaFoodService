package ca.vinaitsolution.vinafoodservice.integration.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AdresseConnecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProduit;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CodeProtocole;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Ecart;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Echange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FrequenceTirage;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.HotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LigneAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroLotAnnonce;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ResultatEchange;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEcart;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEchange;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Valeurs des échanges fournisseurs (VF-28) : bornes et formats validés à la construction, codes stables. */
class EchangesValeursTest {

    @ParameterizedTest
    @ValueSource(strings = {"https://api.fournisseur-fictif.example/v1/", "https://API.Fournisseur-Fictif.example:8443"})
    void doitAdmettreUneAdresseHttpsNommeeEtRetirerLaBarreFinale(String adresse) {
        // Act
        AdresseConnecteur lue = new AdresseConnecteur(adresse);

        // Assert
        assertThat(lue.valeur()).doesNotEndWith("/").startsWith("https://");
    }

    @Test
    void doitRendreLHoteEnMinuscules() {
        // Arrange
        AdresseConnecteur adresse = new AdresseConnecteur("https://API.Fournisseur-Fictif.example/v1");

        // Act
        String hote = adresse.hote();

        // Assert
        assertThat(hote).isEqualTo("api.fournisseur-fictif.example");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"http://api.fictif.example", "https://", "https://usager:mdp@api.fictif.example",
            "https://api.fictif.example/?q=1", "https://api.fictif.example/#ancre", "https://10.0.0.1/v1", "https://[::1]/v1",
            "https://api fictif.example", "https://_fictif.example/v1", "ftp://api.fictif.example", "mailto:prix@fictif.example"})
    void doitRefuserUneAdresseNonConforme(String adresse) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new AdresseConnecteur(adresse));
    }

    @Test
    void doitRefuserUneAdresseTropLongue() {
        // Arrange
        String adresse = "https://api.fictif.example/" + "a".repeat(AdresseConnecteur.MAXIMUM);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new AdresseConnecteur(adresse));
    }

    @Test
    void doitNormaliserLesHotesAutorises() {
        // Act
        HotesAutorises hotes = new HotesAutorises(Set.of(" API.Fictif.example ", "*.fournisseur.example", "localhost"));

        // Assert
        assertThat(hotes.motifs()).containsExactlyInAnyOrder("api.fictif.example", "*.fournisseur.example", "localhost");
    }

    @Test
    void doitPermettreUnHoteExactOuUnSousDomaineDUnMotif() {
        // Arrange
        HotesAutorises hotes = new HotesAutorises(Set.of("api.fictif.example", "*.fournisseur.example"));

        // Act
        List<Boolean> permis = List.of(hotes.permet("API.fictif.example"), hotes.permet("prix.fournisseur.example"),
                hotes.permet("fournisseur.example"), hotes.permet("autre.example"));

        // Assert
        assertThat(permis).containsExactly(true, true, false, false);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "-api.example", "api..example", "http://api.example", "*.*.example", "api.example/v1"})
    void doitRefuserUnMotifDHoteInvalide(String motif) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new HotesAutorises(Set.of(motif)));
    }

    @Test
    void doitRefuserUnMotifDHoteNul() {
        // Arrange
        Set<String> motifs = new HashSet<>(Arrays.asList((String) null));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new HotesAutorises(motifs));
    }

    @Test
    void doitRefuserUnMotifDHoteDePlusDe253Caracteres() {
        // Arrange
        String motif = IntStream.range(0, 5).mapToObj(rang -> "a".repeat(60)).collect(Collectors.joining("."));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new HotesAutorises(Set.of(motif)));
    }

    @Test
    void doitRefuserPlusDeVingtHotes() {
        // Arrange
        Set<String> motifs = IntStream.rangeClosed(1, HotesAutorises.MAXIMUM + 1).mapToObj(rang -> "h" + rang + ".example")
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new HotesAutorises(motifs))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code").containsExactly(HotesAutorises.TROP));
    }

    @Test
    void doitExigerQueLAdresseViseUnHoteAutorise() {
        // Arrange
        AdresseConnecteur adresse = new AdresseConnecteur("https://autre.example/v1");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> EchangesFabrique.hotes().exiger(adresse))
                .satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code").containsExactly(HotesAutorises.NON_AUTORISE));
    }

    @Test
    void doitAccepterLAdresseDUnHoteAutorise() {
        // Arrange
        HotesAutorises hotes = EchangesFabrique.hotes();

        // Act
        hotes.exiger(new AdresseConnecteur(EchangesFabrique.ADRESSE));

        // Assert
        assertThat(hotes.permet(EchangesFabrique.HOTE)).isTrue();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "REST", "r", "rest_json", "1rest"})
    void doitRefuserUnCodeDeProtocoleInvalide(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeProtocole(code));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "Secret", ".secret", "secret/avis"})
    void doitRefuserUneReferenceDeSecretInvalide(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ReferenceSecret(nom));
    }

    @Test
    void doitAdmettreUneReferenceDeSecretEtUnProtocole() {
        // Act
        List<String> lus = List.of(new ReferenceSecret("fournisseur.avis-1").nom(), new CodeProtocole("rest-json").code());

        // Assert
        assertThat(lus).containsExactly("fournisseur.avis-1", "rest-json");
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, FrequenceTirage.MAXIMUM + 1})
    void doitRefuserUneFrequenceHorsBornes(int heures) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FrequenceTirage(heures));
    }

    @Test
    void doitDonnerLIntervalleDeTirageSaufALaDemande() {
        // Act
        List<Optional<Duration>> intervalles = List.of(new FrequenceTirage(24).intervalle(), FrequenceTirage.A_LA_DEMANDE.intervalle());

        // Assert
        assertThat(intervalles).containsExactly(Optional.of(Duration.ofHours(24)), Optional.empty());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " ", "code\u0001", "code\u007f"})
    void doitRefuserUnCodeProduitInvalide(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeProduit(code));
    }

    @Test
    void doitRefuserUnCodeProduitTropLong() {
        // Arrange
        String code = "X".repeat(CodeProduit.MAXIMUM + 1);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeProduit(code));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "-ASN", "ASN 1", "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"})
    void doitRefuserUnNumeroDAvisInvalide(String numero) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NumeroAvis(numero));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "100000", "1.0001"})
    void doitRefuserUneQuantiteAnnonceeHorsBornes(String quantite) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> EchangesFabrique.ligne("DN-1", quantite));
    }

    @Test
    void doitRefuserUneQuantiteAnnonceeAbsente() {
        // Arrange
        CodeProduit code = new CodeProduit("DN-1");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new LigneAvis(code, null, Optional.empty()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"L", "LOT-2026/12.A_1", "9 B", "A234567890123456789012345678901234567890"})
    void doitAdmettreUnNumeroDeLotAnnonceBienForme(String lot) {
        // Act
        NumeroLotAnnonce numero = new NumeroLotAnnonce(lot);

        // Assert
        assertThat(numero.valeur()).isEqualTo(lot);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", " LOT", "-LOT", "LOT\n2", "LOT;DROP", "Lot é", "A2345678901234567890123456789012345678901"})
    void doitRefuserUnNumeroDeLotAnnonceMalForme(String lot) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NumeroLotAnnonce(lot))
                .satisfies(refus -> assertThat(refus.erreurs()).extracting("champ", "code")
                        .containsExactly(org.assertj.core.groups.Tuple.tuple("lot", NumeroLotAnnonce.INVALIDE)));
    }

    @Test
    void doitPorterLaTracabiliteAnnonceeOuAucune() {
        // Act
        List<LigneAvis.Tracabilite> tracabilites = List.of(EchangesFabrique.ligne("DN-1", "1").tracabilite(),
                EchangesFabrique.tracee("DN-2", "1", "L-1", LocalDate.of(2027, 1, 15)).tracabilite());

        // Assert
        assertThat(tracabilites).containsExactly(LigneAvis.Tracabilite.AUCUNE, new LigneAvis.Tracabilite(
                Optional.of(new NumeroLotAnnonce("L-1")), Optional.of(LocalDate.of(2027, 1, 15))));
    }

    @Test
    void doitExigerUneTracabilite() {
        // Arrange
        CodeProduit code = new CodeProduit("DN-1");

        // Act & Assert
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new LigneAvis(code, BigDecimal.ONE, Optional.empty(), null));
    }

    @Test
    void doitExigerLeLotDeLaTracabilite() {
        // Act & Assert
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new LigneAvis.Tracabilite(null, Optional.empty()));
    }

    @Test
    void doitExigerLaPeremptionDeLaTracabilite() {
        // Act & Assert
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new LigneAvis.Tracabilite(Optional.empty(), null));
    }

    @Test
    void doitExigerLIdentifiantDeLaCommandeRattachee() {
        // Act & Assert
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new CommandeRattachee(null));
    }

    @Test
    void doitAdmettreUneQuantiteNulleOuATroisDecimales() {
        // Act
        List<LigneAvis> lignes = List.of(EchangesFabrique.ligne("DN-1", "0"), EchangesFabrique.ligne("DN-2", "1.2500"));

        // Assert
        assertThat(lignes).extracting(LigneAvis::quantite).containsExactly(BigDecimal.ZERO, new BigDecimal("1.2500"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"2026-0042", "C-26-0042", "C-2026-42"})
    void doitRefuserUnAvisSansNumeroDeCommandeValide(String numero) {
        // Arrange
        List<LigneAvis> lignes = List.of(EchangesFabrique.ligne("DN-1", "1"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ContenuAvis(new NumeroAvis("ASN-1"), numero,
                Optional.empty(), lignes)).satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code")
                .containsExactly(ContenuAvis.COMMANDE_INVALIDE));
    }

    @Test
    void doitRefuserUnAvisSansLigne() {
        // Arrange
        NumeroAvis numero = new NumeroAvis("ASN-1");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ContenuAvis(numero, EchangesFabrique.NUMERO_COMMANDE,
                Optional.empty(), List.of())).satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code")
                .containsExactly(ContenuAvis.LIGNES_INVALIDES));
    }

    @Test
    void doitRefuserUnAvisAuxLignesAbsentes() {
        // Arrange
        NumeroAvis numero = new NumeroAvis("ASN-1");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ContenuAvis(numero, EchangesFabrique.NUMERO_COMMANDE,
                Optional.empty(), null));
    }

    @Test
    void doitRefuserUnAvisDePlusDeCinqCentsLignes() {
        // Arrange
        List<LigneAvis> lignes = new ArrayList<>();
        IntStream.rangeClosed(0, ContenuAvis.LIGNES_MAXIMUM).forEach(rang -> lignes.add(EchangesFabrique.ligne("DN-" + rang, "1")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> EchangesFabrique.contenu("ASN-1",
                lignes.toArray(LigneAvis[]::new)));
    }

    @Test
    void doitRefuserUnArticleRepeteDansUnAvis() {
        // Arrange
        LigneAvis ligne = EchangesFabrique.ligne("DN-1", "1");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> EchangesFabrique.contenu("ASN-1", ligne,
                EchangesFabrique.ligne("DN-1", "2"))).satisfies(erreur -> assertThat(erreur.erreurs()).extracting("code")
                .containsExactly(ContenuAvis.ARTICLE_REPETE));
    }

    @Test
    void doitCalculerLaDifferenceAnnonceeMoinsCommandee() {
        // Arrange
        Ecart quantite = new Ecart(TypeEcart.QUANTITE, Optional.of(EchangesFabrique.commandee("DN-1", "3")),
                Optional.of(EchangesFabrique.ligne("DN-1", "2")));
        Ecart manquant = new Ecart(TypeEcart.MANQUANT, Optional.of(EchangesFabrique.commandee("DN-2", "4")), Optional.empty());
        Ecart ajoute = new Ecart(TypeEcart.NON_COMMANDE, Optional.empty(), Optional.of(EchangesFabrique.ligne("DN-3", "1.5")));

        // Act
        List<BigDecimal> differences = List.of(quantite.difference(), manquant.difference(), ajoute.difference());

        // Assert
        assertThat(differences).containsExactly(BigDecimal.ONE.negate(), new BigDecimal("-4"), new BigDecimal("1.5"));
    }

    @Test
    void doitBornerLeResumeDUnEchange() {
        // Arrange
        Optional<String> reference = Optional.of("R".repeat(Echange.Resume.REFERENCE_MAXIMUM + 1));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Echange.Resume(0, 0, Optional.empty(), reference));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 1})
    void doitRefuserUnVolumeOuUneQuarantaineNegatifs(int signe) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Echange.Resume(signe, -signe, Optional.empty(), Optional.empty()));
    }

    @Test
    void doitComposerUnEchangeComplet() {
        // Arrange
        Echange.Nature nature = new Echange.Nature(TypeEchange.PRIX, ResultatEchange.SUCCES, EchangesFabrique.LE, Duration.ofMillis(120));

        // Act
        Echange echange = new Echange(EchangesFabrique.locataire(), EchangesFabrique.fournisseur(), nature,
                new Echange.Resume(2, 1, Optional.empty(), Optional.of("C-2026-0042")));

        // Assert
        assertThat(echange.resume().reference()).contains("C-2026-0042");
    }

    @Test
    void doitExigerLIdentifiantDuFournisseur() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new FournisseurId(null));
    }

    @Test
    void doitExigerLIdentifiantDeLEnvoi() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new EnvoiBonId(null));
    }

    @Test
    void doitExigerLIdentifiantDAvis() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new AvisLivraisonId(null));
    }

    @Test
    void doitPublierLesCodesDePermission() {
        // Act
        List<String> codes = Arrays.stream(PermissionIntegration.values()).map(PermissionIntegration::code).toList();

        // Assert
        assertThat(codes).containsExactly("integration.lire", "integration.reprendre", "integration.connecter", "integration.avis.lire");
    }
}
