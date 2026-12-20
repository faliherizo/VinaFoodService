package ca.vinaitsolution.vinafoodservice.configuration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Tableau de bord du tenant (MT-06 a, règles 3 et 4) : indicateurs retenus, dans l'ordre choisi, de 1 à {@value #MAXIMUM}, sans
 * doublon. Un utilisateur n'en voit que ceux que ses permissions autorisent.
 */
public record TableauDeBord(LocataireId locataire, List<IndicateurTableau> indicateurs) {

    public static final int MAXIMUM = IndicateurTableau.COMPOSITION_MAXIMUM;

    public TableauDeBord {
        Objects.requireNonNull(locataire, "locataire");
        indicateurs = List.copyOf(indicateurs);
        if (!estValide(indicateurs)) {
            throw new IllegalArgumentException("tableau de bord invalide");
        }
    }

    /** Sans configuration : les indicateurs par défaut du code, dans leur ordre de déclaration. */
    public static TableauDeBord parDefaut(LocataireId locataire) {
        return new TableauDeBord(locataire, IndicateurTableau.parDefaut());
    }

    public static boolean estValide(List<IndicateurTableau> indicateurs) {
        return IndicateurTableau.estCompositionValide(indicateurs);
    }

    public List<IndicateurTableau> visibles(Set<String> permissions) {
        return indicateurs.stream().filter(indicateur -> permissions.contains(indicateur.permission())).toList();
    }
}
