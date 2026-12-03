package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Set;

/**
 * Revendication qui identifie la personne : immuable seulement ({@code oid} pour Entra ID, sinon {@code sub}). Courriel et
 * {@code preferred_username} changent de titulaire : ils donneraient le compte d'une personne à une autre (MT-12, règle 6).
 */
public record RevendicationSujet(String valeur) {

    static final String INVALIDE = "locataire.fournisseur.revendication-invalide";
    private static final Set<String> ADMISES = Set.of("oid", "sub");

    public RevendicationSujet {
        if (valeur == null || !ADMISES.contains(valeur)) {
            throw ValidationEchouee.surLeChamp("revendicationSujet", INVALIDE);
        }
    }
}
