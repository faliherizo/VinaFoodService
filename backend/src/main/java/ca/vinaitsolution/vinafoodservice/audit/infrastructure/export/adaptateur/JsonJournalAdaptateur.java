package ca.vinaitsolution.vinafoodservice.audit.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.FormatJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VerificationChaineVue;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Journal en JSON (MT-05, règle 5) : {@code {verification, entrees}}, entrées avec leur contenu et leur chaînage. */
@Component
public class JsonJournalAdaptateur implements FormatJournal {

    private final JsonMapper json;

    public JsonJournalAdaptateur(JsonMapper json) {
        this.json = json;
    }

    @Override
    public String format() {
        return "JSON";
    }

    @Override
    public byte[] produire(List<EntreeJournalVue> entrees, VerificationChaineVue verification) {
        Map<String, Object> document = new LinkedHashMap<>();
        document.put("verification", Map.of("estIntegre", verification.estIntegre(), "entrees", verification.entrees(),
                "premierRangAltere", verification.premierRangAltere().map(Object.class::cast).orElse("")));
        document.put("entrees", entrees.stream().map(JsonJournalAdaptateur::entree).toList());
        return json.writeValueAsBytes(document);
    }

    private static Map<String, Object> entree(EntreeJournalVue entree) {
        Map<String, Object> champs = new LinkedHashMap<>();
        champs.put("rang", entree.rang());
        champs.put("horodatage", entree.horodatage().toString());
        champs.put("acteur", entree.acteur());
        champs.put("domaine", entree.domaine());
        champs.put("objet", entree.objet());
        champs.put("version", entree.version());
        champs.put("contenu", entree.contenu());
        champs.put("empreintePrecedente", entree.chainage().precedente());
        champs.put("empreinte", entree.chainage().empreinte());
        return champs;
    }
}
