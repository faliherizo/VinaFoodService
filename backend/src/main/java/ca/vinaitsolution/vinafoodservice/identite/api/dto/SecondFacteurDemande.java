package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Code du second facteur et défi reçu après le mot de passe (jamais dans {@code toString()}). */
public record SecondFacteurDemande(String organisation, String defi, String code) {

    @Override
    public String toString() {
        return "SecondFacteurDemande[defi=***, code=***]";
    }
}
