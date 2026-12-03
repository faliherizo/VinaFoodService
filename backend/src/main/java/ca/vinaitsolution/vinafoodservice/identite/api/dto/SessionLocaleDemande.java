package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Connexion par compte local : code de l'organisation, identifiant, mot de passe (jamais dans {@code toString()}). */
public record SessionLocaleDemande(String organisation, String identifiant, String motDePasse) {

    @Override
    public String toString() {
        return "SessionLocaleDemande[organisation=" + organisation + ", motDePasse=***]";
    }
}
