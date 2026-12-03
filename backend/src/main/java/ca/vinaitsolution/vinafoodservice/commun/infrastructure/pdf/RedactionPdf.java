package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.documentinterchange.logicalstructure.PDStructureElement;

import java.io.IOException;
import java.util.List;

/**
 * Rédaction d'un rapport tabulaire balisé, page par page (Lettre, paysage au-delà de 5 colonnes) : titre {@code H1}, paragraphes {@code P},
 * puis tableau {@code Table/TR/TH|TD} dont la ligne d'en-têtes est répétée, en artefact, en haut de chaque nouvelle
 * page ; filets et numéros de page sont des artefacts. L'ordre du contenu est l'ordre de lecture.
 */
public final class RedactionPdf {

    /** Lettre US paysage, au-delà de {@link #COLONNES_PORTRAIT} colonnes (ST-08 bis, H-1). */
    static final PDRectangle PAYSAGE = new PDRectangle(PDRectangle.LETTER.getHeight(), PDRectangle.LETTER.getWidth());
    static final PDRectangle PORTRAIT = PDRectangle.LETTER;
    static final int COLONNES_PORTRAIT = 5;
    static final float MARGE = 36;
    static final float PIED = 18;
    static final float TITRE = 16;
    static final float TEXTE = 10;
    static final float TABLEAU = 8;
    static final float INTERLIGNE = 1.3f;
    static final float RETRAIT = 3;
    private static final float ESPACE_APRES_BLOC = 6;
    private static final float GRIS_ENTETE = 0.9f;
    private static final float GRIS_FILET = 0.45f;

    private final PDDocument pdf;
    private final PolicesPdf polices;
    private final StructurePdf structure;
    private PDPageContentStream flux;
    private PDRectangle format = PORTRAIT;
    private float haut;

    public RedactionPdf(PDDocument pdf, PolicesPdf polices, StructurePdf structure) {
        this.pdf = pdf;
        this.polices = polices;
        this.structure = structure;
    }

    public void rediger(DocumentPdf document) throws IOException {
        format = document.entetes().size() > COLONNES_PORTRAIT ? PAYSAGE : PORTRAIT;
        TableauMisEnForme tableau = TableauMisEnForme.de(document, polices, format.getWidth() - 2 * MARGE);
        nouvellePage();
        bloc(StructurePdf.enfant(structure.document(), "H1"), polices.affichable(document.titre()), true, TITRE);
        for (String paragraphe : document.preambule()) {
            bloc(StructurePdf.enfant(structure.document(), "P"), polices.affichable(paragraphe), false, TEXTE);
        }
        PDStructureElement table = StructurePdf.enfant(structure.document(), "Table");
        rangee(tableau, tableau.entetes(), StructurePdf.enfant(table, "TR"));
        for (TableauMisEnForme.Rangee rangee : tableau.rangees()) {
            if (haut - rangee.hauteur() < MARGE + PIED) {
                nouvellePage();
                rangee(tableau, tableau.entetes(), null);
            }
            rangee(tableau, rangee, StructurePdf.enfant(table, "TR"));
        }
        flux.close();
        paginer(document.pagination());
    }

    private void nouvellePage() throws IOException {
        if (flux != null) {
            flux.close();
        }
        PDPage page = new PDPage(format);
        pdf.addPage(page);
        structure.declarer(page);
        flux = new PDPageContentStream(pdf, page);
        haut = format.getHeight() - MARGE;
    }

    private void bloc(PDStructureElement element, String texte, boolean estGras, float taille) throws IOException {
        List<String> lignes = Coupure.lignes(texte, format.getWidth() - 2 * MARGE,
                morceau -> polices.largeur(morceau, estGras, taille));
        flux.beginMarkedContent(COSName.getPDFName(element.getStructureType()), structure.marquer(element));
        ecrire(lignes, new Position(MARGE, haut), estGras, taille);
        flux.endMarkedContent();
        haut -= lignes.size() * taille * INTERLIGNE + ESPACE_APRES_BLOC;
    }

    /** Rangée balisée sous {@code tr} (en-têtes de la première page, ou données) ; sans {@code tr}, artefact répété. */
    private void rangee(TableauMisEnForme tableau, TableauMisEnForme.Rangee rangee, PDStructureElement tr)
            throws IOException {
        filets(tableau, rangee);
        if (tr == null) {
            flux.beginMarkedContent(COSName.ARTIFACT, StructurePdf.artefact("Pagination"));
        }
        float gauche = MARGE;
        for (int colonne = 0; colonne < tableau.largeurs().length; colonne++) {
            cellule(rangee, colonne, gauche, tr);
            gauche += (float) tableau.largeurs()[colonne];
        }
        if (tr == null) {
            flux.endMarkedContent();
        }
        haut -= rangee.hauteur();
    }

    private void cellule(TableauMisEnForme.Rangee rangee, int colonne, float gauche, PDStructureElement tr)
            throws IOException {
        Position position = new Position(gauche + RETRAIT, haut - RETRAIT);
        if (tr == null) {
            ecrire(rangee.cellules().get(colonne), position, rangee.estEntete(), TABLEAU);
            return;
        }
        PDStructureElement element = rangee.estEntete() ? StructurePdf.enteteDeColonne(tr)
                : StructurePdf.enfant(tr, "TD");
        flux.beginMarkedContent(COSName.getPDFName(element.getStructureType()), structure.marquer(element));
        ecrire(rangee.cellules().get(colonne), position, rangee.estEntete(), TABLEAU);
        flux.endMarkedContent();
    }

    private void filets(TableauMisEnForme tableau, TableauMisEnForme.Rangee rangee) throws IOException {
        flux.beginMarkedContent(COSName.ARTIFACT);
        float gauche = MARGE;
        for (double largeur : tableau.largeurs()) {
            flux.addRect(gauche, haut - rangee.hauteur(), (float) largeur, rangee.hauteur());
            gauche += (float) largeur;
        }
        flux.setStrokingColor(GRIS_FILET);
        flux.setNonStrokingColor(GRIS_ENTETE);
        if (rangee.estEntete()) {
            flux.fillAndStroke();
        } else {
            flux.stroke();
        }
        flux.setNonStrokingColor(0f);
        flux.endMarkedContent();
    }

    private void ecrire(List<String> lignes, Position position, boolean estGras, float taille) throws IOException {
        if (lignes.isEmpty()) {
            return;
        }
        flux.beginText();
        flux.setFont(polices.police(estGras), taille);
        flux.setLeading(taille * INTERLIGNE);
        flux.newLineAtOffset(position.gauche(), position.haut() - taille);
        for (String ligne : lignes) {
            flux.showText(ligne);
            flux.newLine();
        }
        flux.endText();
    }

    /** « Page n de N » en bas à droite de chaque page, en artefact de pagination. */
    private void paginer(String modele) throws IOException {
        List<PDPage> pages = structure.pages();
        for (int numero = 1; numero <= pages.size(); numero++) {
            String texte = polices.affichable(modele.replace("{0}", Integer.toString(numero))
                    .replace("{1}", Integer.toString(pages.size())));
            try (PDPageContentStream pied = new PDPageContentStream(pdf, pages.get(numero - 1),
                    PDPageContentStream.AppendMode.APPEND, true)) {
                pied.beginMarkedContent(COSName.ARTIFACT, StructurePdf.artefact("Pagination"));
                pied.beginText();
                pied.setFont(polices.police(false), TABLEAU);
                pied.newLineAtOffset(format.getWidth() - MARGE - polices.largeur(texte, false, TABLEAU), MARGE);
                pied.showText(texte);
                pied.endText();
                pied.endMarkedContent();
            }
        }
    }

    private record Position(float gauche, float haut) {
    }
}
