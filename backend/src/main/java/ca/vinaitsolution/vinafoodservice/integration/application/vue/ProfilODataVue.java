package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Map;

/** Profil OData du connecteur comptable (VF-47) : noms distants par code, filtre incrémental, envoi du secret et version (0 : défaut). */
public record ProfilODataVue(Map<String, String> collections, Map<String, String> champs, String filtreIncremental, String envoiSecret,
                             long version) {

    public ProfilODataVue {
        collections = Map.copyOf(collections);
        champs = Map.copyOf(champs);
    }
}
