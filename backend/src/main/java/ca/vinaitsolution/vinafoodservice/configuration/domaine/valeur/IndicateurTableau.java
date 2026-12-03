package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Indicateurs du tableau de bord (MT-06 a, règle 3) : stratégies fermées du code, chacune exigeant la permission de lecture du
 * module qui la calcule. L'ordre de déclaration est l'ordre par défaut.
 */
public enum IndicateurTableau {
    CAS_SUIVIS("surveillance.lire"),
    ALERTES_A_TRAITER("alerte.lire"),
    ALERTES_EMISES("alerte.lire"),
    ECLOSIONS_OUVERTES("eclosion.lire"),
    SIGNAUX("eclosion.lire"),
    EXCEPTIONS("integration.lire"),
    CONNECTEURS_ACTIFS("integration.lire");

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
