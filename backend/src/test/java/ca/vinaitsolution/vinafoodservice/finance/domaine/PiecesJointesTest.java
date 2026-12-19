package ca.vinaitsolution.vinafoodservice.finance.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.PieceJointeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.PiecesJointesCloses;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.PlafondPiecesJointes;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ContenuPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FormatPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NomPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PieceJointeId;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Pièces jointes des demandes (VF-41, EF-43 ; ADR 0169) : format reconnu par les octets, taille bornée, PDF actif refusé même
 * échappé, nom nettoyé, empreinte SHA-256, plafond de cinq et demande close.
 */
class PiecesJointesTest {

    static final byte[] PDF = "%PDF-1.7\n1 0 obj << /Type /Catalog >> endobj\n%%EOF".getBytes(StandardCharsets.ISO_8859_1);
    static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 0};
    static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};

    private final PieceJointe.Demande emise = new PieceJointe.Demande(new LocataireId(UUID.randomUUID()),
            new DemandeId(UUID.randomUUID()), EtatAjustement.EMISE, 4);
    private final PieceJointe.Depot depot = new PieceJointe.Depot(new Acteur("acheteur"), Instant.parse("2026-12-15T14:00:00Z"));

    private static byte[] pdf(String corps) {
        return ("%PDF-1.7\n" + corps + "\n%%EOF").getBytes(StandardCharsets.ISO_8859_1);
    }

    @Test
    void doitJoindreUnPdfAvecSonFormatSaTailleEtSonEmpreinte() {
        // Act
        PieceJointe piece = emise.joindre(new PieceJointeId(UUID.randomUUID()), new NomPieceJointe("bl.pdf"),
                PDF, depot);

        // Assert
        assertThat(piece.fichier().format()).isEqualTo(FormatPieceJointe.PDF);
        assertThat(piece.fichier().taille()).isEqualTo(PDF.length);
        assertThat(piece.fichier().empreinte()).hasSize(64).matches("[0-9a-f]{64}").isEqualTo(ContenuPieceJointe.empreinte(PDF.clone()));
        assertThat(piece.locataire()).isEqualTo(emise.locataire());
        assertThat(piece.demande()).isEqualTo(emise.id());
        assertThat(ContenuPieceJointe.empreinte(new byte[0]))
                .isEqualTo("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
    }

    @Test
    void doitReconnaitreLesImagesParLeursOctets() {
        // Act
        List<FormatPieceJointe> formats = List.of(ContenuPieceJointe.admettre(PNG), ContenuPieceJointe.admettre(JPEG));

        // Assert
        assertThat(formats).containsExactly(FormatPieceJointe.PNG, FormatPieceJointe.JPEG);
        assertThat(FormatPieceJointe.parTypeMedia("image/png")).contains(FormatPieceJointe.PNG);
        assertThat(FormatPieceJointe.parTypeMedia("text/html")).isEmpty();
        assertThat(FormatPieceJointe.detecter(new byte[] {(byte) 0xFF})).isEmpty();
    }

    static Stream<Arguments> fichiersRefuses() {
        return Stream.of(Arguments.of(new byte[0], ContenuPieceJointe.TAILLE_INVALIDE),
                Arguments.of(new byte[ContenuPieceJointe.TAILLE_MAXIMALE + 1], ContenuPieceJointe.TAILLE_INVALIDE),
                Arguments.of("<html>".getBytes(StandardCharsets.UTF_8), ContenuPieceJointe.FORMAT_INVALIDE));
    }

    @ParameterizedTest
    @MethodSource("fichiersRefuses")
    void doitRefuserUnFichierVideTropGrosOuDUnAutreFormat(byte[] octets, String code) {
        // Act & Assert
        assertThatThrownBy(() -> ContenuPieceJointe.admettre(octets)).isInstanceOfSatisfying(ValidationEchouee.class,
                refus -> assertThat(refus.erreurs().getFirst().code()).isEqualTo(code));
    }

    @Test
    void doitAdmettreUnFichierDeTailleMaximale() {
        // Arrange
        byte[] maximal = Arrays.copyOf(PNG, ContenuPieceJointe.TAILLE_MAXIMALE);

        // Act
        FormatPieceJointe format = ContenuPieceJointe.admettre(maximal);

        // Assert
        assertThat(format).isEqualTo(FormatPieceJointe.PNG);
    }

    @ParameterizedTest
    @ValueSource(strings = {"<< /S /JavaScript /JS (app.alert(1)) >>", "<< /OpenAction << /S /Launch /F (calc) >> >>",
            "<< /EmbeddedFiles << >> /Type /EmbeddedFile >>", "<< /RichMedia << >> >>", "<< /S /J#61vaScript >>", "<< /#4A#53 (x) >>"})
    void doitRefuserUnPdfPorteurDeContenuActifMemeEchappe(String corps) {
        // Act & Assert
        assertThatThrownBy(() -> ContenuPieceJointe.admettre(pdf(corps))).isInstanceOfSatisfying(ValidationEchouee.class, refus -> assertThat(refus.erreurs().getFirst().code()).isEqualTo(ContenuPieceJointe.CONTENU_ACTIF));
    }

    @Test
    void doitAdmettreUnPdfSansContenuActifEtUneImageQuiContiendraitCesMots() {
        // Arrange
        byte[] image = Arrays.copyOf(PNG, PNG.length + 11);
        System.arraycopy("/JavaScript".getBytes(StandardCharsets.ISO_8859_1), 0, image, PNG.length, 11);
        byte[] sain = pdf("<< /Type /Page /Contents 4 0 R >> % prix # 12");

        // Act
        List<FormatPieceJointe> formats = List.of(ContenuPieceJointe.admettre(sain), ContenuPieceJointe.admettre(image));

        // Assert
        assertThat(formats).containsExactly(FormatPieceJointe.PDF, FormatPieceJointe.PNG);
    }

    @Test
    void doitRefuserUneSixiemePiece() {
        // Arrange
        PieceJointe.Demande pleine = new PieceJointe.Demande(emise.locataire(), emise.id(), EtatAjustement.ACCEPTEE, 5);
        PieceJointeId id = new PieceJointeId(UUID.randomUUID());
        NomPieceJointe nom = new NomPieceJointe("photo.png");

        // Act & Assert
        assertThatThrownBy(() -> pleine.joindre(id, nom, PNG, depot)).isInstanceOf(PlafondPiecesJointes.class)
                .hasMessage(PlafondPiecesJointes.CODE);
    }

    @ParameterizedTest
    @EnumSource(value = EtatAjustement.class, names = {"REFUSEE", "REGLEE"})
    void doitRefuserUnePieceSurUneDemandeClose(EtatAjustement close) {
        // Arrange
        PieceJointe.Demande demande = new PieceJointe.Demande(emise.locataire(), emise.id(), close, 0);
        PieceJointeId id = new PieceJointeId(UUID.randomUUID());
        NomPieceJointe nom = new NomPieceJointe("photo.png");

        // Act & Assert
        assertThatThrownBy(() -> demande.joindre(id, nom, PNG, depot)).isInstanceOf(PiecesJointesCloses.class)
                .hasMessage(PiecesJointesCloses.CODE);
    }

    @Test
    void doitJoindreUneImageAUnBrouillon() {
        // Arrange
        PieceJointe.Demande brouillon = new PieceJointe.Demande(emise.locataire(), emise.id(), EtatAjustement.BROUILLON, 0);

        // Act
        PieceJointe piece = brouillon.joindre(new PieceJointeId(UUID.randomUUID()), new NomPieceJointe("photo.png"), PNG, depot);

        // Assert
        assertThat(piece.fichier().format()).isEqualTo(FormatPieceJointe.PNG);
        assertThat(new PieceJointeIntrouvable()).hasMessage("finance.piece-jointe.introuvable");
    }

    @Test
    void doitNettoyerLeNomRecu() {
        // Act
        List<String> noms = List.of(NomPieceJointe.saisi("C:\\Documents\\bon de livraison.pdf ").valeur(),
                NomPieceJointe.saisi("dossier/photo.png").valeur(), NomPieceJointe.saisi("x".repeat(120)).valeur());

        // Assert
        assertThat(noms).containsExactly("bon de livraison.pdf", "photo.png", "x".repeat(120));
    }

    @ParameterizedTest
    @ValueSource(strings = {"x", " ", "dossier/", "a\u0000b"})
    void doitRefuserUnNomSaisiInvalide(String saisi) {
        // Arrange
        String invalide = saisi.equals("x") ? "x".repeat(121) : saisi;

        // Act & Assert
        assertThatThrownBy(() -> NomPieceJointe.saisi(invalide)).isInstanceOfSatisfying(ValidationEchouee.class,
                refus -> assertThat(refus.erreurs().getFirst().code()).isEqualTo(NomPieceJointe.NOM_INVALIDE));
    }

    @Test
    void doitRefuserUnNomAbsentOuPorteurDUnChemin() {
        // Arrange
        List<ThrowingCallable> noms = List.of(() -> NomPieceJointe.saisi(null), () -> new NomPieceJointe(null),
                () -> new NomPieceJointe("a/b"), () -> new NomPieceJointe("a\\b"));

        // Act
        List<Throwable> refus = noms.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(refus).hasSize(4).allMatch(ValidationEchouee.class::isInstance);
    }

    @Test
    void doitExigerChaqueDonneeDUnePiece() {
        // Arrange
        PieceJointe.Fichier fichier = new PieceJointe.Fichier(new NomPieceJointe("a.pdf"), FormatPieceJointe.PDF, 1, "0");
        PieceJointeId id = new PieceJointeId(UUID.randomUUID());

        List<ThrowingCallable> constructions = List.of(() -> new PieceJointe(null, emise.id(), id, fichier, depot),
                () -> new PieceJointe(emise.locataire(), null, id, fichier, depot), () -> new PieceJointe(emise.locataire(), emise.id(), null, fichier, depot),
                () -> new PieceJointe(emise.locataire(), emise.id(), id, null, depot), () -> new PieceJointe(emise.locataire(), emise.id(), id, fichier, null),
                () -> new PieceJointe.Fichier(null, FormatPieceJointe.PDF, 1, "0"), () -> new PieceJointe.Fichier(fichier.nom(), null, 1, "0"),
                () -> new PieceJointe.Fichier(fichier.nom(), FormatPieceJointe.PDF, 1, null), () -> new PieceJointe.Depot(null, Instant.EPOCH),
                () -> new PieceJointe.Depot(new Acteur("a"), null), () -> new PieceJointeId(null));

        // Act
        List<Throwable> refus = constructions.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(refus).hasSize(11).allMatch(NullPointerException.class::isInstance);
    }
}
