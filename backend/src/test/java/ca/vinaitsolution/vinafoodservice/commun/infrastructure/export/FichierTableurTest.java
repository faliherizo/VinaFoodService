package ca.vinaitsolution.vinafoodservice.commun.infrastructure.export;

import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Formats tabulaires communs (VM-14b) : CSV UTF-8 avec marque, point-virgule, neutralisation des formules et citation au besoin,
 * contexte avant le tableau ; classeur XLSX filtrable, nombres numériques, feuille du contexte.
 */
class FichierTableurTest {

    private static final TableExport TABLE = new TableExport("Rapport", new TableExport.Contexte("Périmètre",
            List.of(List.of("Période", "2026-01-01 → 2026-06-30"))), List.of("Molécule", "DDD"),
            List.of(List.of(CelluleExport.de("MERO"), CelluleExport.nombre(new BigDecimal("12.5"))),
                    List.of(CelluleExport.de("-1"), CelluleExport.entier(-3))));

    @ParameterizedTest(name = "« {0} » → {1}")
    @CsvSource(delimiter = '|', quoteCharacter = '~', value = {"=SOMME(A1)|'=SOMME(A1)", "+1+1|'+1+1", "@cmd|'@cmd",
        "-12|-12", "texte simple|texte simple", "a;b|\"a;b\"", "dit \"oui\"|\"dit \"\"oui\"\"\"", "~~|~~"})
    void doitNeutraliserLesFormulesEtCiterAuBesoin(String texte, String attendu) {
        // Act
        String cellule = FichierTableur.cellule(CelluleExport.de(texte));

        // Assert
        assertThat(cellule).isEqualTo(attendu);
    }

    @Test
    void doitNeJamaisNeutraliserUnNombre() {
        // Act
        String cellule = FichierTableur.cellule(CelluleExport.entier(-3));

        // Assert
        assertThat(cellule).isEqualTo("-3");
    }

    @Test
    void doitEcrireLeContexteAvantLeTableau() {
        // Act
        String contenu = new String(FichierTableur.csv(TABLE), StandardCharsets.UTF_8);

        // Assert
        assertThat(contenu).isEqualTo("﻿Période;2026-01-01 → 2026-06-30\r\n\r\nMolécule;DDD\r\nMERO;12.5\r\n-1;-3\r\n");
    }

    @Test
    void doitOmettreUnContexteVide() {
        // Arrange
        TableExport sansContexte = new TableExport("Rapport", TableExport.Contexte.AUCUN, TABLE.entetes(), TABLE.lignes());

        // Act
        String contenu = new String(FichierTableur.csv(sansContexte), StandardCharsets.UTF_8);

        // Assert
        assertThat(contenu).startsWith("﻿Molécule;DDD\r\n");
    }

    @Test
    void doitEcrireUnClasseurFiltrableEtSonContexte() throws IOException {
        // Act
        XSSFWorkbook classeur = new XSSFWorkbook(new ByteArrayInputStream(FichierTableur.xlsx(TABLE)));

        // Assert
        assertThat(classeur.getSheetAt(0).getCTWorksheet().getAutoFilter().getRef()).isEqualTo("A1:B3");
        assertThat(classeur.getSheetAt(0).getRow(1).getCell(1).getNumericCellValue()).isEqualTo(12.5);
        assertThat(classeur.getSheetAt(0).getRow(2).getCell(0).getStringCellValue()).isEqualTo("-1");
        assertThat(classeur.getSheetName(1)).isEqualTo("Périmètre");
        assertThat(classeur.getSheetAt(1).getRow(0).getCell(1).getStringCellValue()).isEqualTo("2026-01-01 → 2026-06-30");
    }

    @Test
    void doitEcrireUnClasseurSansContexteNiLigne() throws IOException {
        // Arrange
        TableExport vide = new TableExport("Vide", TableExport.Contexte.AUCUN, List.of("A"), List.of());

        // Act
        XSSFWorkbook classeur = new XSSFWorkbook(new ByteArrayInputStream(FichierTableur.xlsx(vide)));

        // Assert
        assertThat(classeur.getNumberOfSheets()).isEqualTo(1);
        assertThat(classeur.getSheetAt(0).getCTWorksheet().getAutoFilter().getRef()).isEqualTo("A1:A2");
    }

    @Test
    void doitRendreNonVerifieeUneErreurDEcriture() {
        // Act & Assert
        assertThatExceptionOfType(UncheckedIOException.class).isThrownBy(() -> EcritureFichier.octets(sortie -> {
            throw new IOException("disque plein");
        })).withRootCauseInstanceOf(IOException.class);
    }
}
