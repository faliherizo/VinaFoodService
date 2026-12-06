package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Indicateurs du tableau de bord (MT-06 a, règle 3 ; EF-60, ADR 0141) : stratégies fermées du code, calculées par le module
 * pilotage, chacune exigeant la permission de lecture du module qui la publie. L'ordre de déclaration est l'ordre par défaut.
 */
public enum IndicateurTableau {
    COUTS_SERVIS("pilotage.lire"),
    PRESENCES_PREVUES("prevision.lire"),
    PERTES("pilotage.lire"),
    COMMANDES_A_VALIDER("approvisionnement.lire"),
    COMMANDES_ENVOYEES("approvisionnement.lire"),
    VALEUR_INVENTAIRE("inventaire.lire"),
    DENREES_A_SURVEILLER("inventaire.lire"),
    CYCLES_EN_VALIDATION("menu.lire"),
    ALERTES("inventaire.lire");

    private final String permission;

    IndicateurTableau(String permission) {
        this.permission = permission;
    }

    public String permission() {
        return permission;
    }

    public static Optional<IndicateurTableau> parNom(String nom) {
        return Arrays.stream(values()).filter(indicateur -> indicateur.name().equals(nom)).findFirst();
    }
}
