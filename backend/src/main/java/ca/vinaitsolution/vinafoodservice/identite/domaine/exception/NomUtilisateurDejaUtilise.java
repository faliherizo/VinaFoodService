package ca.vinaitsolution.vinafoodservice.identite.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Un autre compte provisionné porte déjà ce nom d'utilisateur ou cet identifiant externe dans le tenant. */
public class NomUtilisateurDejaUtilise extends ConflitMetier {

    public static final String CODE = "identite.scim.utilisateur-deja-existant";

    public NomUtilisateurDejaUtilise() {
        super(CODE);
    }
}
