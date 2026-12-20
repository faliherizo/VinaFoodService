package ca.vinaitsolution.vinafoodservice.configuration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Le nom est déjà celui d'un autre profil du tenant, ou un rôle vient d'être rattaché à un autre profil entre la vérification et
 * l'écriture (VF-52) : 409.
 */
public class ProfilCompositionEnConflit extends ConflitMetier {

    public static final String CODE = "configuration.tableau.profil-en-conflit";

    public ProfilCompositionEnConflit() {
        super(CODE);
    }
}
