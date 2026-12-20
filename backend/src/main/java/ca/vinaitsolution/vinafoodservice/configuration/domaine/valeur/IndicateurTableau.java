package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.Optional;

/**
 * Indicateurs du tableau de bord (MT-06 a, règle 3 ; EF-60, ADR 0141) : stratégies fermées du code, calculées par le module
 * pilotage, chacune exigeant la permission de lecture du module qui la publie. L'ordre de déclaration est l'ordre par défaut ; le
 * budget (VF-52, ADR 0180) n'entre pas dans la composition par défaut : il s'annonce même à qui ne le lit pas, le tenant le retient.
 */
public enum IndicateurTableau {
    COUTS_SERVIS("pilotage.lire", true),
    PRESENCES_PREVUES("prevision.lire", true),
    PERTES("pilotage.lire", true),
    COMMANDES_A_VALIDER("approvisionnement.lire", true),
    COMMANDES_ENVOYEES("approvisionnement.lire", true),
    VALEUR_INVENTAIRE("inventaire.lire", true),
    DENREES_A_SURVEILLER("inventaire.lire", true),
    CYCLES_EN_VALIDATION("menu.lire", true),
    ALERTES("inventaire.lire", true),
    /** Consommation du budget à date (VF-52, EF-60 → EF-51, EF-52). */
    BUDGET("finance.budget.lire", false);

    private final String permission;
    private final boolean estParDefaut;

    IndicateurTableau(String permission, boolean estParDefaut) {
        this.permission = permission;
        this.estParDefaut = estParDefaut;
    }

    /** Indicateurs au plus dans une composition (MT-06 a, règle 3). */
    public static final int COMPOSITION_MAXIMUM = 12;

    /** Une composition retient de 1 à {@value #COMPOSITION_MAXIMUM} indicateurs, sans doublon. */
    public static boolean estCompositionValide(List<IndicateurTableau> indicateurs) {
        return !indicateurs.isEmpty() && indicateurs.size() <= COMPOSITION_MAXIMUM && Set.copyOf(indicateurs).size() == indicateurs.size();
    }

    /** Composition par défaut, sans configuration du tenant : les indicateurs par défaut, dans l'ordre de déclaration. */
    public static List<IndicateurTableau> parDefaut() {
        return Arrays.stream(values()).filter(indicateur -> indicateur.estParDefaut).toList();
    }

    public String permission() {
        return permission;
    }

    public static Optional<IndicateurTableau> parNom(String nom) {
        return Arrays.stream(values()).filter(indicateur -> indicateur.name().equals(nom)).findFirst();
    }
}
