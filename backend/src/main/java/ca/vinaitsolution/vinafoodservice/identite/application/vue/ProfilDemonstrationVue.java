package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.util.Map;

/** Profil de démonstration proposé à la connexion (ADR 0018) : code, libellés par langue, portée (« locataire » ou « plateforme »). */
public record ProfilDemonstrationVue(String code, Map<String, String> libelles, String portee) {

    public ProfilDemonstrationVue {
        libelles = Map.copyOf(libelles);
    }
}
