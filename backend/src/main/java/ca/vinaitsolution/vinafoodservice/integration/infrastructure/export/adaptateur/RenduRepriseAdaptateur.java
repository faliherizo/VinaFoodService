package ca.vinaitsolution.vinafoodservice.integration.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.CelluleExport;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.FichierTableur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.TableExport;
import ca.vinaitsolution.vinafoodservice.integration.application.port.RenduReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ColonneRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ErreurLigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FichierRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.GabaritRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.RapportLotVue;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Fichiers de la reprise par le CSV du socle (UTF-8 avec marque, point-virgule, cellule texte commençant comme une formule
 * neutralisée) : le gabarit n'a que son en-tête, dans la langue demandée ; le rapport a une ligne par erreur (une seule, sans
 * erreur, pour une ligne reprise), avec le message qui dit quoi corriger, jamais la valeur saisie.
 */
@Component
public class RenduRepriseAdaptateur implements RenduReprise {

    static final String CSV = "text/csv;charset=UTF-8";
    private static final String ANGLAIS = "en";
    private static final String PREFIXE = "integration.reprise.rapport.";
    private static final List<String> ENTETES = List.of("ligne", "statut", "cle", "colonne", "erreur", "message");

    private final MessageSource messages;

    public RenduRepriseAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    @Override
    public FichierRepriseVue gabarit(GabaritRepriseVue gabarit, String langue) {
        boolean anglais = estAnglais(langue);
        List<String> entete = gabarit.colonnes().stream().map(colonne -> anglais ? colonne.nomEn() : colonne.nomFr()).toList();
        return new FichierRepriseVue("gabarit-" + gabarit.type() + ".csv", CSV,
                FichierTableur.csv(new TableExport(gabarit.type(), TableExport.Contexte.AUCUN, entete, List.of())));
    }

    @Override
    public FichierRepriseVue rapport(RapportLotVue rapport, List<ColonneRepriseVue> colonnes, String langue) {
        Locale locale = Locale.forLanguageTag(langue);
        boolean anglais = estAnglais(langue);
        Map<String, String> noms = colonnes.stream().collect(Collectors.toMap(ColonneRepriseVue::nomFr,
                colonne -> anglais ? colonne.nomEn() : colonne.nomFr()));
        Function<String, String> texte = code -> messages.getMessage(code, null, code, locale);
        List<List<CelluleExport>> lignes = rapport.lignes().stream().flatMap(ligne -> cellules(ligne, noms, texte)).toList();
        String numero = String.format(Locale.ROOT, "L-%04d", rapport.numero());
        return new FichierRepriseVue("rapport-" + numero + ".csv", CSV, FichierTableur.csv(new TableExport(numero,
                TableExport.Contexte.AUCUN, ENTETES.stream().map(entete -> texte.apply(PREFIXE + entete)).toList(), lignes)));
    }

    private static Stream<List<CelluleExport>> cellules(LigneLotVue ligne, Map<String, String> noms, Function<String, String> texte) {
        CelluleExport numero = CelluleExport.entier(ligne.numero());
        CelluleExport statut = CelluleExport.de(texte.apply(PREFIXE + "statut." + ligne.statut()));
        CelluleExport cle = CelluleExport.de(ligne.cle());
        if (ligne.erreurs().isEmpty()) {
            return Stream.of(List.of(numero, statut, cle, CelluleExport.de(""), CelluleExport.de(""), CelluleExport.de("")));
        }
        return ligne.erreurs().stream().map(erreur -> List.of(numero, statut, cle, CelluleExport.de(colonne(erreur, noms)),
                CelluleExport.de(erreur.code()), CelluleExport.de(texte.apply(erreur.code()))));
    }

    private static String colonne(ErreurLigneLotVue erreur, Map<String, String> noms) {
        return erreur.colonne().map(nom -> noms.getOrDefault(nom, nom)).orElse("");
    }

    private static boolean estAnglais(String langue) {
        return Locale.forLanguageTag(langue).getLanguage().equals(ANGLAIS);
    }
}
