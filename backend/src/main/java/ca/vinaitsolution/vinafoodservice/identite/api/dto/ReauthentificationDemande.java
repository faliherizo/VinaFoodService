package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Mot de passe ressaisi avant un geste sensible (ASVS V3.7.1) ; jamais dans {@code toString()}. */
public record ReauthentificationDemande(String motDePasse) {

    @Override
    public String toString() {
        return "ReauthentificationDemande[motDePasse=***]";
    }
}
