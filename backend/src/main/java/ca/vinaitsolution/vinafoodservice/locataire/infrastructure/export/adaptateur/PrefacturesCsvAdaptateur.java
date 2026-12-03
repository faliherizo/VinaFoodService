package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.ExportPrefactures;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Export CSV (UTF-8 avec marque, point-virgule) ; toute cellule commençant par = + - @, tabulation ou retour chariot est neutralisée (injection de formule). */
@Component
public class PrefacturesCsvAdaptateur implements ExportPrefactures {

    private static final String MARQUE_UTF8 = "﻿";
    private static final String FORMULES = "=+-@\t\r";

    private final LignesPrefacturesAdaptateur table;

    public PrefacturesCsvAdaptateur(LignesPrefacturesAdaptateur table) {
        this.table = table;
    }

    @Override
    public String format() {
        return "csv";
    }

    @Override
    public byte[] produire(List<PrefactureVue> prefactures) {
        return Stream.concat(Stream.of(table.entetes()), table.lignes(prefactures).stream()).map(PrefacturesCsvAdaptateur::ligne)
                .collect(Collectors.joining("\r\n", MARQUE_UTF8, "\r\n")).getBytes(StandardCharsets.UTF_8);
    }

    private static String ligne(List<String> cellules) {
        return cellules.stream().map(PrefacturesCsvAdaptateur::cellule).collect(Collectors.joining(";"));
    }

    public static String cellule(String valeur) {
        String sure = !valeur.isEmpty() && FORMULES.indexOf(valeur.charAt(0)) >= 0 ? "'" + valeur : valeur;
        return "\"" + sure.replace("\"", "\"\"") + "\"";
    }
}
