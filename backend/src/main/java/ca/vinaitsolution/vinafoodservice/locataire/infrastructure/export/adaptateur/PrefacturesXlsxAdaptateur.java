package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.ExportPrefactures;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.List;

/** Export XLSX (Apache POI, ADR de ST-08) : une feuille, cellules en texte (aucune formule évaluée). */
@Component
public class PrefacturesXlsxAdaptateur implements ExportPrefactures {

    private static final String FEUILLE = "prefactures";

    private final LignesPrefacturesAdaptateur table;

    public PrefacturesXlsxAdaptateur(LignesPrefacturesAdaptateur table) {
        this.table = table;
    }

    @Override
    public String format() {
        return "xlsx";
    }

    @Override
    public byte[] produire(List<PrefactureVue> prefactures) {
        List<List<String>> lignes = table.lignes(prefactures);
        return octets(sortie -> {
            try (XSSFWorkbook classeur = new XSSFWorkbook()) {
                Sheet feuille = classeur.createSheet(FEUILLE);
                ecrire(feuille.createRow(0), table.entetes());
                for (int rang = 0; rang < lignes.size(); rang++) {
                    ecrire(feuille.createRow(rang + 1), lignes.get(rang));
                }
                classeur.write(sortie);
            }
        });
    }

    /** Octets écrits par l'écriture ; une erreur d'entrée-sortie devient une erreur non vérifiée. */
    public static byte[] octets(Ecriture ecriture) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream();
        try {
            ecriture.ecrire(sortie);
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
        return sortie.toByteArray();
    }

    /** Écriture d'un classeur dans un flux. */
    @FunctionalInterface
    public interface Ecriture {
        void ecrire(OutputStream sortie) throws IOException;
    }

    private static void ecrire(Row ligne, List<String> cellules) {
        for (int colonne = 0; colonne < cellules.size(); colonne++) {
            ligne.createCell(colonne).setCellValue(cellules.get(colonne));
        }
    }
}
