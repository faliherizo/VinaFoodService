package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.cos.COSString;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureElement;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Rapport tabulaire PDF/A-2b et PDF/UA de bout en bout (ADR 0028, 0054, 0055), tel qu'un bon de commande (VF-09) ou un rapport le
 * produira : balisage et ordre de lecture, en-têtes répétés en artefact, pagination, format selon le nombre de colonnes,
 * métadonnées XMP échappées, intention de sortie sRGB et identifiant stable pour une même graine.
 */
class RedactionPdfTest {

    private static final String PAGINATION = "Bon de commande — Page {0} de {1}";

    @Test
    void doitBaliserUnLongTableauEnPortraitEtRepeterSesEntetesSurChaquePage() throws IOException {
        // Arrange
        DocumentPdf document = document(3, 120);

        // Act
        byte[] octets = produire(document, "graine");

        // Assert
        examiner(octets, pdf -> {
            assertThat(pdf.getNumberOfPages()).isGreaterThan(1);
            PDPage premiere = pdf.getPage(0);
            assertThat(premiere.getMediaBox().getWidth()).isLessThan(premiere.getMediaBox().getHeight());
            assertThat(pdf.getDocumentCatalog().getMarkInfo().isMarked()).isTrue();
            assertThat(pdf.getDocumentCatalog().getLanguage()).isEqualTo("fr-CA");
            assertThat(pdf.getDocumentCatalog().getViewerPreferences().displayDocTitle()).isTrue();
            assertThat(pdf.getDocumentCatalog().getStructureTreeRoot().getParentTreeNextKey()).isEqualTo(pdf.getNumberOfPages());
            assertThat(texte(pdf, 2)).contains("Denrée", "Quantité", "Page 2 de " + pdf.getNumberOfPages());
        });
    }

    @Test
    void doitStructurerTitreParagraphesEtTableauDansLOrdreDeLecture() throws IOException {
        // Arrange
        DocumentPdf document = document(2, 2);

        // Act
        byte[] octets = produire(document, "graine");

        // Assert
        examiner(octets, pdf -> {
            PDStructureElement racine = (PDStructureElement) pdf.getDocumentCatalog().getStructureTreeRoot().getKids().getFirst();
            assertThat(racine.getStructureType()).isEqualTo("Document");
            assertThat(racine.getKids()).extracting(enfant -> ((PDStructureElement) enfant).getStructureType())
                    .containsExactly("H1", "P", "Table");
            PDStructureElement table = (PDStructureElement) racine.getKids().getLast();
            PDStructureElement entetes = (PDStructureElement) table.getKids().getFirst();
            assertThat(entetes.getKids()).extracting(enfant -> ((PDStructureElement) enfant).getStructureType())
                    .containsOnly("TH");
        });
    }

    @Test
    void doitPasserEnPaysageAuDelaDeCinqColonnes() throws IOException {
        // Arrange
        DocumentPdf document = document(6, 3);

        // Act
        byte[] octets = produire(document, "graine");

        // Assert
        examiner(octets, pdf -> {
            PDPage page = pdf.getPage(0);
            assertThat(page.getMediaBox().getWidth()).isGreaterThan(page.getMediaBox().getHeight());
        });
    }

    @Test
    void doitDeclarerLArchivageSrgbEtUnIdentifiantStablePourUneMemeGraine() throws IOException {
        // Arrange
        DocumentPdf document = document(2, 1);
        byte[] premier = produire(document, "bon-42|2026-12-03");
        byte[] autre = produire(document, "bon-43|2026-12-03");

        // Act
        byte[] second = produire(document, "bon-42|2026-12-03");

        // Assert
        assertThat(identifiant(premier)).isEqualTo(identifiant(second)).isNotEqualTo(identifiant(autre));
        examiner(premier, pdf -> {
            assertThat(pdf.getDocumentCatalog().getOutputIntents()).singleElement()
                    .satisfies(intention -> assertThat(intention.getOutputConditionIdentifier()).isEqualTo(ArchivagePdf.SRGB));
        });
    }

    @Test
    void doitPorterLeTitreEchappeDansLesMetadonneesXmp() throws IOException {
        // Arrange
        DocumentPdf document = new DocumentPdf("R&D <\"cuisine\">", "en-CA", List.of(), List.of("Item"), List.of(List.of("")), PAGINATION);

        // Act
        byte[] octets = produire(document, "graine");

        // Assert
        examiner(octets, pdf -> {
            String xmp = new String(pdf.getDocumentCatalog().getMetadata().toByteArray(), StandardCharsets.UTF_8);
            assertThat(xmp).contains("R&amp;D &lt;&quot;cuisine&quot;&gt;", "<rdf:li>en-CA</rdf:li>", "<pdfaid:part>2</pdfaid:part>",
                    "<pdfuaid:part>1</pdfuaid:part>");
            assertThat(pdf.getDocumentInformation().getTitle()).isEqualTo("R&D <\"cuisine\">");
        });
    }

    private static DocumentPdf document(int colonnes, int lignes) {
        List<String> entetes = IntStream.range(0, colonnes).mapToObj(colonne -> List.of("Denrée", "Quantité", "Unité", "Fournisseur",
                "Site", "Prix").get(colonne)).toList();
        List<List<String>> donnees = IntStream.range(0, lignes).mapToObj(ligne -> IntStream.range(0, colonnes)
                .mapToObj(colonne -> "Valeur " + ligne + "-" + colonne).toList()).toList();
        return new DocumentPdf("Bon de commande BC-42", "fr-CA", List.of("Camp de démonstration, livraison du 8 décembre 2026."),
                entetes, donnees, PAGINATION);
    }

    private static byte[] produire(DocumentPdf document, String graine) throws IOException {
        try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            StructurePdf structure = StructurePdf.preparer(pdf, document.titre(), document.langue());
            ArchivagePdf.appliquer(pdf, graine);
            new RedactionPdf(pdf, PolicesPdf.charger(pdf, police("NotoSans-Regular.ttf"), police("NotoSans-Bold.ttf")), structure)
                    .rediger(document);
            structure.achever();
            pdf.save(sortie);
            return sortie.toByteArray();
        }
    }

    private static byte[] police(String fichier) throws IOException {
        try (InputStream source = RedactionPdfTest.class.getClassLoader().getResourceAsStream("polices/" + fichier)) {
            return source.readAllBytes();
        }
    }

    private static String texte(PDDocument pdf, int page) throws IOException {
        PDFTextStripper extraction = new PDFTextStripper();
        extraction.setStartPage(page);
        extraction.setEndPage(page);
        return extraction.getText(pdf);
    }

    private static String identifiant(byte[] octets) throws IOException {
        return lire(octets, pdf -> {
            COSArray identifiant = (COSArray) pdf.getDocument().getTrailer().getDictionaryObject(COSName.ID);
            return ((COSString) identifiant.getObject(0)).toHexString();
        });
    }

    /** Ouvre le PDF produit le temps des vérifications : la convention AAA proscrit le {@code try} dans le corps d'un essai. */
    private static void examiner(byte[] octets, Examen examen) throws IOException {
        lire(octets, pdf -> {
            examen.sur(pdf);
            return null;
        });
    }

    private static <T> T lire(byte[] octets, Lecture<T> lecture) throws IOException {
        try (PDDocument pdf = Loader.loadPDF(octets)) {
            return lecture.sur(pdf);
        }
    }

    @FunctionalInterface
    private interface Examen {
        void sur(PDDocument pdf) throws IOException;
    }

    @FunctionalInterface
    private interface Lecture<T> {
        T sur(PDDocument pdf) throws IOException;
    }
}
