package ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.EntreeJournalConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.audit.infrastructure.persistance.jpa.EntreeJournalConfigurationJpa;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.SortedMap;
import java.util.TreeMap;

/** Entrée du journal ⇄ enregistrement JPA ; contenu aplati ⇄ objet JSON {chemin: valeur}. */
@Component
public class AuditPersistanceMappeur {

    private static final TypeReference<TreeMap<String, String>> CONTENU = new TypeReference<>() {
    };

    private final JsonMapper json;

    public AuditPersistanceMappeur(JsonMapper json) {
        this.json = json;
    }

    public EntreeJournalConfigurationJpa versJpa(EntreeJournalConfiguration entree) {
        Modification modification = entree.modification();
        return new EntreeJournalConfigurationJpa(new EntreeJournalConfigurationJpa.Cle(entree.locataire().valeur(), entree.rang()),
                new EntreeJournalConfigurationJpa.Champs(entree.horodatage(), modification.acteur(), modification.domaine().code(),
                        modification.domaine().famille()),
                new EntreeJournalConfigurationJpa.Suite(modification.objet(), entree.version(), json.writeValueAsString(modification.contenu()),
                        entree.chainage().precedente(), entree.chainage().empreinte()));
    }

    public SortedMap<String, String> contenu(String texte) {
        return json.readValue(texte, CONTENU);
    }
}
