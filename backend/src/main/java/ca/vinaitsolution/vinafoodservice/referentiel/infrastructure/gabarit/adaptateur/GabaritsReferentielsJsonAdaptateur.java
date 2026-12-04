package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.gabarit.adaptateur;

import ca.vinaitsolution.vinafoodservice.referentiel.application.port.GabaritsReferentiels;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueGabaritVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.GabaritVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurGabaritVue;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Gabarits livrés avec l'application, lus du classpath ({@code referentiel/gabarits/<code>.json}) : jamais d'un chemin ou d'une URL
 * fournis de l'extérieur (VF-00b, OWASP A08). Un code hors format ne désigne aucun gabarit.
 */
@Component
public class GabaritsReferentielsJsonAdaptateur implements GabaritsReferentiels {

    static final String DOSSIER = "referentiel/gabarits/";
    private static final Pattern FORMAT = Pattern.compile("[a-z0-9][a-z0-9-]{0,39}");

    private final JsonMapper json;

    public GabaritsReferentielsJsonAdaptateur(JsonMapper json) {
        this.json = json;
    }

    @Override
    public Optional<GabaritVue> charger(String code) {
        if (code == null || !FORMAT.matcher(code).matches()) {
            return Optional.empty();
        }
        // Jackson ferme le flux lu, en succès comme en échec (AUTO_CLOSE_SOURCE) ; un gabarit malformé lève JacksonException.
        InputStream source = ouvrir(DOSSIER + code + ".json");
        return source == null ? Optional.empty() : Optional.of(json.readValue(source, GabaritJson.class).vue());
    }

    /** Schéma du fichier : propre à l'adaptateur, il ne devient pas le modèle de l'application. */
    record GabaritJson(String code, int version, List<CatalogueJson> catalogues) {

        GabaritVue vue() {
            return new GabaritVue(code, version, catalogues.stream().map(CatalogueJson::vue).toList());
        }
    }

    record CatalogueJson(String code, Map<String, String> libelles, List<ValeurJson> valeurs) {

        CatalogueGabaritVue vue() {
            return new CatalogueGabaritVue(code, libelles, valeurs.stream().map(valeur -> new ValeurGabaritVue(valeur.code(),
                    valeur.libelles())).toList());
        }
    }

    record ValeurJson(String code, Map<String, String> libelles) {
    }

    /** Ressource du classpath, ou {@code null} si elle n'existe pas. */
    InputStream ouvrir(String ressource) {
        return getClass().getClassLoader().getResourceAsStream(ressource);
    }
}
