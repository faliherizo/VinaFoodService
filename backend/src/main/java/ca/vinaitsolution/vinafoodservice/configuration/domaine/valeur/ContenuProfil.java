package ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Ce que le tenant décide pour un profil du tableau de bord (VF-52, ADR 0180) : son nom (1 à {@value #NOM_MAX} caractères), sa
 * priorité (1 à {@value #PRIORITE_MAX}, 1 la plus forte) qui départage une personne dont les rôles relèvent de plusieurs profils,
 * les rôles du tenant qui y sont rattachés (au plus {@value #ROLES_MAX}) et les indicateurs retenus, dans l'ordre (mêmes règles que
 * la composition par défaut).
 */
public record ContenuProfil(String nom, int priorite, Set<UUID> roles, List<IndicateurTableau> indicateurs) {

    public static final int NOM_MAX = 80;
    public static final int PRIORITE_MAX = 99;
    public static final int ROLES_MAX = 50;

    public ContenuProfil {
        Objects.requireNonNull(nom, "nom");
        roles = Set.copyOf(roles);
        indicateurs = List.copyOf(indicateurs);
        if (!estNomValide(nom) || !estPrioriteValide(priorite) || roles.size() > ROLES_MAX || !IndicateurTableau.estCompositionValide(indicateurs)) {
            throw new IllegalArgumentException("profil de tableau de bord invalide");
        }
    }

    public static boolean estNomValide(String nom) {
        return nom.equals(nom.strip()) && !nom.isEmpty() && nom.length() <= NOM_MAX;
    }

    public static boolean estPrioriteValide(int priorite) {
        return priorite >= 1 && priorite <= PRIORITE_MAX;
    }
}
