package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Ouverture du compte local d'un utilisateur : adresse où envoyer le lien de définition du mot de passe. */
public record CompteLocalDemande(String courriel) {

    @Override
    public String toString() {
        return "CompteLocalDemande[courriel=***]";
    }
}
