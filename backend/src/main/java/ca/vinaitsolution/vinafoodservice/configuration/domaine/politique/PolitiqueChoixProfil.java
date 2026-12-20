package ca.vinaitsolution.vinafoodservice.configuration.domaine.politique;

import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Profil d'une personne (VF-52, ADR 0180) : parmi les profils rattachés à l'un de ses rôles, celui de plus forte priorité (le plus
 * petit nombre), puis le premier par nom (sans égard à la casse), puis par identifiant. Déterministe : la même personne voit le même
 * tableau de bord, quel que soit l'ordre de lecture. Aucun profil : la composition par défaut du tenant.
 */
public final class PolitiqueChoixProfil {

    private static final Comparator<ProfilComposition> ORDRE = Comparator
            .comparingInt((ProfilComposition profil) -> profil.contenu().priorite())
            .thenComparing(profil -> profil.contenu().nom(), String.CASE_INSENSITIVE_ORDER)
            .thenComparing(profil -> profil.id().valeur());

    private PolitiqueChoixProfil() {
    }

    public static Optional<ProfilComposition> choisir(List<ProfilComposition> profils, Set<UUID> roles) {
        return profils.stream().filter(profil -> profil.concerne(roles)).min(ORDRE);
    }

    /** Ordre d'affichage et de choix des profils. */
    public static List<ProfilComposition> ordonner(List<ProfilComposition> profils) {
        return profils.stream().sorted(ORDRE).toList();
    }
}
