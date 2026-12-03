package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Nouveau mot de passe défini par le lien reçu : organisation, jeton du lien et mot de passe (jamais dans {@code toString()}). */
public record NouveauMotDePasseDemande(String organisation, String jeton, String motDePasse) {

    @Override
    public String toString() {
        return "NouveauMotDePasseDemande[organisation=" + organisation + ", jeton=***, motDePasse=***]";
    }
}
