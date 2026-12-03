package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentCatalog;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.common.PDMetadata;
import org.apache.pdfbox.pdmodel.common.PDNumberTreeNode;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDMarkInfo;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDParentTreeValue;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureElement;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureNode;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureTreeRoot;
import org.apache.pdfbox.pdmodel.documentinterchange.taggedpdf.PDTableAttributeObject;
import org.apache.pdfbox.pdmodel.documentinterchange.markedcontent.PDMarkedContent;
import org.apache.pdfbox.pdmodel.documentinterchange.markedcontent.PDPropertyList;
import org.apache.pdfbox.pdmodel.interactive.viewerpreferences.PDViewerPreferences;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Balisage d'un document (PDF/UA visé, ADR 0028) : catalogue marqué, langue, titre affiché et métadonnées XMP
 * ({@code pdfuaid:part 1}) ; arbre de structure dont chaque contenu marqué (MCID) est rattaché à son élément ; arbre
 * parent qui relie chaque page à ses éléments. Les éléments de mise en page répétés sont des artefacts.
 */
public final class StructurePdf {

    static final COSName TABS = COSName.getPDFName("Tabs");

    private final PDStructureTreeRoot racine;
    private final PDStructureElement document;
    private final Map<Integer, COSArray> elementsParPage = new LinkedHashMap<>();
    private final List<PDPage> pages = new ArrayList<>();

    private StructurePdf(PDStructureTreeRoot racine, PDStructureElement document) {
        this.racine = racine;
        this.document = document;
    }

    /** Prépare le catalogue (langue BCP 47, titre) et la racine de structure {@code Document}. */
    public static StructurePdf preparer(PDDocument pdf, String titre, String langue) throws IOException {
        pdf.setVersion(1.7f);
        PDDocumentCatalog catalogue = pdf.getDocumentCatalog();
        catalogue.setLanguage(langue);
        PDMarkInfo marquage = new PDMarkInfo();
        marquage.setMarked(true);
        catalogue.setMarkInfo(marquage);
        PDViewerPreferences preferences = new PDViewerPreferences(new COSDictionary());
        preferences.setDisplayDocTitle(true);
        catalogue.setViewerPreferences(preferences);
        intituler(pdf, titre, langue);
        PDStructureTreeRoot racine = new PDStructureTreeRoot();
        catalogue.setStructureTreeRoot(racine);
        return new StructurePdf(racine, enfant(racine, "Document"));
    }

    /** Même titre dans le dictionnaire d'information et dans les métadonnées XMP (exigence PDF/UA). */
    private static void intituler(PDDocument pdf, String titre, String langue) throws IOException {
        pdf.getDocumentInformation().setTitle(titre);
        PDMetadata metadonnees = new PDMetadata(pdf);
        metadonnees.importXMPMetadata(MetadonneesXmp.pour(titre, langue).getBytes(StandardCharsets.UTF_8));
        pdf.getDocumentCatalog().setMetadata(metadonnees);
    }

    public PDStructureElement document() {
        return document;
    }

    /** Déclare une page : ordre de tabulation selon la structure et entrée de l'arbre parent. */
    public void declarer(PDPage page) {
        int cle = pages.size();
        page.setStructParents(cle);
        page.getCOSObject().setName(TABS, "S");
        pages.add(page);
        elementsParPage.put(cle, new COSArray());
    }

    public static PDStructureElement enfant(PDStructureNode parent, String type) {
        PDStructureElement element = new PDStructureElement(type, parent);
        parent.appendKid(element);
        return element;
    }

    /** En-tête de colonne : {@code TH} portée « colonne ». */
    public static PDStructureElement enteteDeColonne(PDStructureNode rangee) {
        PDStructureElement entete = enfant(rangee, "TH");
        PDTableAttributeObject attributs = new PDTableAttributeObject();
        attributs.setScope(PDTableAttributeObject.SCOPE_COLUMN);
        entete.addAttribute(attributs);
        return entete;
    }

    /**
     * Réserve le prochain MCID de la page courante (la dernière déclarée) pour un contenu marqué de l'élément : il est
     * rattaché à l'élément et à l'arbre parent, puis passé tel quel à {@code beginMarkedContent(tag, mcid)} (propriétés
     * en ligne, sans ressource de page par contenu marqué).
     */
    public int marquer(PDStructureElement element) {
        PDPage page = pages.getLast();
        COSArray elements = elementsParPage.get(pages.size() - 1);
        COSDictionary proprietes = new COSDictionary();
        int mcid = elements.size();
        proprietes.setInt(COSName.MCID, mcid);
        elements.add(element);
        element.setPage(page);
        element.appendKid(PDMarkedContent.create(COSName.getPDFName(element.getStructureType()), proprietes));
        return mcid;
    }

    /** Propriétés d'un artefact de pagination (en-tête de tableau répété, numéro de page), une fois par page. */
    public static PDPropertyList artefact(String type) {
        COSDictionary proprietes = new COSDictionary();
        proprietes.setName(COSName.TYPE, type);
        return PDPropertyList.create(proprietes);
    }

    public List<PDPage> pages() {
        return List.copyOf(pages);
    }

    /** Termine l'arbre parent : une entrée par page, ses éléments dans l'ordre des MCID. */
    public void achever() {
        PDNumberTreeNode arbre = new PDNumberTreeNode(PDParentTreeValue.class);
        Map<Integer, PDParentTreeValue> valeurs = new LinkedHashMap<>();
        elementsParPage.forEach((cle, elements) -> valeurs.put(cle, new PDParentTreeValue(elements)));
        arbre.setNumbers(valeurs);
        racine.setParentTree(arbre);
        racine.setParentTreeNextKey(pages.size());
    }
}
