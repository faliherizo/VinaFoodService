package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;


import java.util.List;
import java.util.stream.IntStream;

/**
 * Tableau prêt à dessiner : largeurs de colonnes, et chaque rangée (en-têtes en gras puis données) découpée en lignes
 * de texte affichable, avec sa hauteur. Le découpage précède le dessin pour savoir si une rangée tient sur la page.
 */
public record TableauMisEnForme(double[] largeurs, Rangee entetes, List<Rangee> rangees) {

    public TableauMisEnForme {
        largeurs = largeurs.clone();
        rangees = List.copyOf(rangees);
    }

    @Override
    public double[] largeurs() {
        return largeurs.clone();
    }

    public static TableauMisEnForme de(DocumentPdf document, PolicesPdf polices, double disponible) {
        List<String> entetes = document.entetes().stream().map(polices::affichable).toList();
        List<List<String>> lignes = document.lignes().stream()
                .map(ligne -> ligne.stream().map(polices::affichable).toList()).toList();
        GrilleColonnes.Mesures mesures = new GrilleColonnes.Mesures(
                texte -> polices.largeur(texte, true, RedactionPdf.TABLEAU),
                texte -> polices.largeur(texte, false, RedactionPdf.TABLEAU), RedactionPdf.RETRAIT);
        double[] largeurs = GrilleColonnes.largeurs(entetes, lignes, mesures, disponible);
        return new TableauMisEnForme(largeurs, Rangee.de(entetes, largeurs, polices, true),
                lignes.stream().map(ligne -> Rangee.de(ligne, largeurs, polices, false)).toList());
    }

    /** Lignes de texte de chaque cellule et hauteur de la rangée (au moins une ligne, retraits compris). */
    public record Rangee(List<List<String>> cellules, float hauteur, boolean estEntete) {

        public Rangee {
            cellules = cellules.stream().map(List::copyOf).toList();
        }

        static Rangee de(List<String> textes, double[] largeurs, PolicesPdf polices, boolean estEntete) {
            List<List<String>> cellules = IntStream.range(0, textes.size())
                    .mapToObj(colonne -> Coupure.lignes(textes.get(colonne), largeurs[colonne] - 2 * RedactionPdf.RETRAIT,
                            texte -> polices.largeur(texte, estEntete, RedactionPdf.TABLEAU)))
                    .toList();
            int lignes = Math.max(1, cellules.stream().mapToInt(List::size).max().orElse(1));
            float hauteur = lignes * RedactionPdf.TABLEAU * RedactionPdf.INTERLIGNE + 2 * RedactionPdf.RETRAIT;
            return new Rangee(cellules, hauteur, estEntete);
        }
    }
}
