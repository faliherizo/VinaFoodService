package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.List;
import java.util.Set;

/**
 * Langues offertes aux utilisateurs du tenant : le français canadien (langue de référence) est obligatoire ; seules les
 * langues dont l'interface est livrée sont admises. Ordre conservé, sans doublon.
 */
public record LanguesActives(List<String> valeurs) {

    public static final String REFERENCE = "fr-CA";
    static final Set<String> LIVREES = Set.of(REFERENCE, "en-CA");
    static final String INVALIDES = "locataire.langues-invalides";

    public LanguesActives {
        if (valeurs == null || !valeurs.contains(REFERENCE) || !LIVREES.containsAll(valeurs)
                || Set.copyOf(valeurs).size() != valeurs.size()) {
            throw ValidationEchouee.surLeChamp("languesActives", INVALIDES);
        }
        valeurs = List.copyOf(valeurs);
    }
}
