package ca.vinaitsolution.vinafoodservice.commun.infrastructure.export;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Tableau exporté en CSV ou en classeur XLSX (EF-06), une seule implantation pour tous les modules (VM-14b).
 * <ul>
 *   <li>CSV : UTF-8 avec marque (Excel reconnaît l'encodage), point-virgule, CRLF ; le contexte précède le tableau, séparé par une
 *   ligne vide ; une cellule texte qui commence par {@code = + - @}, une tabulation ou un retour chariot (et qui ne s'écrit pas
 *   comme un nombre) est neutralisée par une
 *   apostrophe (injection de formule, OWASP) ; une cellule est citée si elle contient {@code ;}, un guillemet ou un saut de ligne.</li>
 *   <li>XLSX : feuille du tableau (en-têtes en gras, figés, filtrables ; nombres en cellules numériques), puis feuille du contexte.</li>
 * </ul>
 */
public final class FichierTableur {

    private static final String MARQUE_UTF8 = "﻿";
    private static final String FORMULES = "=+-@\t\r";
    /** Un texte qui s'écrit comme un nombre (« -12 », « 3.5 ») n'est pas une formule : il reste tel quel. */
    private static final Pattern NOMBRE = Pattern.compile("-?\\d+(\\.\\d+)?");

    private FichierTableur() {
    }

    public static byte[] csv(TableExport table) {
        Stream<String> contexte = table.contexte().estVide() ? Stream.empty() : Stream.concat(table.contexte().lignes().stream()
                .map(ligne -> ligne.stream().map(CelluleExport::de).toList()).map(FichierTableur::ligne), Stream.of(""));
        Stream<String> tableau = Stream.concat(Stream.of(ligne(table.entetes().stream().map(CelluleExport::de).toList())),
                table.lignes().stream().map(FichierTableur::ligne));
        return Stream.concat(contexte, tableau).collect(Collectors.joining("\r\n", MARQUE_UTF8, "\r\n"))
                .getBytes(StandardCharsets.UTF_8);
    }

    private static String ligne(List<CelluleExport> cellules) {
        return cellules.stream().map(FichierTableur::cellule).collect(Collectors.joining(";"));
    }

    static String cellule(CelluleExport cellule) {
        String texte = cellule.texte();
        boolean estFormule = cellule.nombre().isEmpty() && !texte.isEmpty() && FORMULES.indexOf(texte.charAt(0)) >= 0
                && !NOMBRE.matcher(texte).matches();
        String neutralisee = estFormule ? "'" + texte : texte;
        boolean doitCiter = neutralisee.contains(";") || neutralisee.contains("\"") || neutralisee.contains("\n")
                || neutralisee.contains("\r");
        return doitCiter ? "\"" + neutralisee.replace("\"", "\"\"") + "\"" : neutralisee;
    }

    public static byte[] xlsx(TableExport table) {
        return EcritureFichier.octets(sortie -> {
            try (XSSFWorkbook classeur = new XSSFWorkbook()) {
                CellStyle gras = gras(classeur);
                Sheet feuille = classeur.createSheet(WorkbookUtil.createSafeSheetName(table.titre()));
                rangee(feuille.createRow(0), table.entetes().stream().map(CelluleExport::de).toList(), gras);
                for (int rang = 0; rang < table.lignes().size(); rang++) {
                    rangee(feuille.createRow(rang + 1), table.lignes().get(rang), null);
                }
                feuille.createFreezePane(0, 1);
                feuille.setAutoFilter(new CellRangeAddress(0, Math.max(table.lignes().size(), 1), 0, table.entetes().size() - 1));
                contexte(classeur, table.contexte(), gras);
                classeur.write(sortie);
            }
        });
    }

    private static void contexte(XSSFWorkbook classeur, TableExport.Contexte contexte, CellStyle gras) {
        if (contexte.estVide()) {
            return;
        }
        Sheet feuille = classeur.createSheet(WorkbookUtil.createSafeSheetName(contexte.titre()));
        for (int rang = 0; rang < contexte.lignes().size(); rang++) {
            List<String> ligne = contexte.lignes().get(rang);
            Row rangee = feuille.createRow(rang);
            for (int colonne = 0; colonne < ligne.size(); colonne++) {
                Cell cellule = rangee.createCell(colonne);
                cellule.setCellValue(ligne.get(colonne));
                cellule.setCellStyle(colonne == 0 ? gras : null);
            }
        }
    }

    private static void rangee(Row rangee, List<CelluleExport> cellules, CellStyle style) {
        for (int colonne = 0; colonne < cellules.size(); colonne++) {
            CelluleExport valeur = cellules.get(colonne);
            Cell cellule = rangee.createCell(colonne);
            if (valeur.nombre().isPresent()) {
                cellule.setCellValue(valeur.nombre().get().doubleValue());
            } else {
                cellule.setCellValue(valeur.texte());
            }
            cellule.setCellStyle(style);
        }
    }

    private static CellStyle gras(XSSFWorkbook classeur) {
        CellStyle gras = classeur.createCellStyle();
        Font police = classeur.createFont();
        police.setBold(true);
        gras.setFont(police);
        return gras;
    }
}
