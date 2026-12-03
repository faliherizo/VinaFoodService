package ca.vinaitsolution.vinafoodservice.identite.api.dto;

/** Premier code de l'application d'authentification et mot de passe ressaisi (jamais dans {@code toString()}). */
public record ConfirmationEnrolementDemande(String code, String motDePasse) {

    @Override
    public String toString() {
        return "ConfirmationEnrolementDemande[code=***, motDePasse=***]";
    }
}
