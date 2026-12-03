package ca.vinaitsolution.vinafoodservice.audit.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.FormatJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VerificationChaineVue;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Journal en CSV (MT-05, règle 5) : UTF-8 avec marque d'ordre, point-virgule, CRLF ; vérification de la chaîne en tête ; une
 * cellule commençant par = + - @, tabulation ou retour chariot est préfixée d'une apostrophe (injection de formule, OWASP).
 */
@Component
public class CsvJournalAdaptateur implements FormatJournal {

    private static final List<String> ENTETES = List.of("rang", "horodatage", "acteur", "domaine", "objet", "version", "contenu",
            "empreinte_precedente", "empreinte");

    @Override
    public String format() {
        return "CSV";
    }

    @Override
    public byte[] produire(List<EntreeJournalVue> entrees, VerificationChaineVue verification) {
        Stream<List<String>> verifie = Stream.of(List.of("chaine_integre", String.valueOf(verification.estIntegre()), "entrees",
                String.valueOf(verification.entrees()), "premier_rang_altere",
                verification.premierRangAltere().map(String::valueOf).orElse("")));
        Stream<List<String>> lignes = entrees.stream().map(entree -> List.of(String.valueOf(entree.rang()), entree.horodatage().toString(),
                entree.acteur(), entree.domaine(), entree.objet(), String.valueOf(entree.version()), contenu(entree),
                entree.chainage().precedente(), entree.chainage().empreinte()));
        return Stream.of(verifie, Stream.of(ENTETES), lignes).flatMap(flux -> flux).map(CsvJournalAdaptateur::ligne)
                .collect(Collectors.joining("\r\n", "﻿", "\r\n")).getBytes(StandardCharsets.UTF_8);
    }

    private static String contenu(EntreeJournalVue entree) {
        return entree.contenu().entrySet().stream().map(champ -> champ.getKey() + "=" + champ.getValue()).collect(Collectors.joining(" | "));
    }

    private static String ligne(List<String> cellules) {
        return cellules.stream().map(CsvJournalAdaptateur::cellule).collect(Collectors.joining(";"));
    }

    static String cellule(String valeur) {
        String sure = !valeur.isEmpty() && "=+-@\t\r".indexOf(valeur.charAt(0)) >= 0 ? "'" + valeur : valeur;
        return "\"" + sure.replace("\"", "\"\"") + "\"";
    }
}
