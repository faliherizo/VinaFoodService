package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinafoodservice.locataire.application.vue.PrefactureVue;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Table commune aux formats d'export (MT-10 c, règle 5) : en-têtes et natures de ligne traduits dans la langue de la requête ; une
 * ligne par ligne de préfacture, puis une par taxe, puis le total. Aucun renseignement de santé ni utilisateur nommé.
 */
@Component
public class LignesPrefacturesAdaptateur {

    static final List<String> COLONNES = List.of("code", "nom", "periode", "nature", "reference", "quantite", "prixUnitaire", "montant");
    private static final String PREFIXE = "locataire.prefacture.export.";

    private final MessageSource messages;

    public LignesPrefacturesAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    public List<String> entetes() {
        return COLONNES.stream().map(colonne -> traduire(PREFIXE + colonne)).toList();
    }

    public List<List<String>> lignes(List<PrefactureVue> prefactures) {
        List<List<String>> lignes = new ArrayList<>();
        prefactures.forEach(prefacture -> lignes.addAll(lignes(prefacture)));
        return lignes;
    }

    private List<List<String>> lignes(PrefactureVue prefacture) {
        List<String> entete = List.of(prefacture.tenant().code(), prefacture.tenant().nom(), prefacture.periode());
        Stream<List<String>> lignes = prefacture.lignes().stream().map(ligne -> List.of(traduire(PREFIXE + "nature." + ligne.type()),
                ligne.reference(), String.valueOf(ligne.quantite()), ligne.prixUnitaire().toPlainString(), ligne.montant().toPlainString()));
        Stream<List<String>> taxes = prefacture.taxes().stream().map(taxe -> List.of(taxe.libelle(), taxe.code(), "",
                taxe.taux().toPlainString(), taxe.montant().toPlainString()));
        Stream<List<String>> total = Stream.of(List.of(traduire(PREFIXE + "nature.TOTAL"), "", "", "",
                prefacture.totaux().total().toPlainString()));
        return Stream.of(lignes, taxes, total).flatMap(suite -> suite)
                .map(cellules -> Stream.concat(entete.stream(), cellules.stream()).toList()).toList();
    }

    private String traduire(String code) {
        return messages.getMessage(code, null, code, LocaleContextHolder.getLocale());
    }
}
