package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Paramètres d'une règle de composition, données du tenant (ADR 0005, 0119) : familles, accords proscrits, seuil, types de repas
 * visés (vides : tous) et types de plat. Chaque stratégie ne lit que ceux qu'elle déclare.
 */
public record ParametresRegle(Set<FamilleId> familles, List<Accord> accords, Optional<Integer> seuil, Set<TypeRepasId> typesRepas,
                              Set<TypePlatId> typesPlat) {

    /** Nombre maximal de valeurs d'une liste de paramètres. */
    public static final int VALEURS_MAX = 50;
    static final String TROP_NOMBREUX = "menu.regle.parametres-trop-nombreux";

    public ParametresRegle {
        familles = borne(Set.copyOf(familles), Parametre.FAMILLES);
        accords = borne(List.copyOf(accords), Parametre.ACCORDS);
        Objects.requireNonNull(seuil, "seuil");
        typesRepas = borne(Set.copyOf(typesRepas), Parametre.TYPES_REPAS);
        typesPlat = borne(Set.copyOf(typesPlat), Parametre.TYPES_PLAT);
    }

    /** La règle vise-t-elle ce type de repas ? Sans type de repas déclaré, elle les vise tous. */
    public boolean vise(TypeRepasId typeRepas) {
        return typesRepas.isEmpty() || typesRepas.contains(typeRepas);
    }

    /** Le paramètre a-t-il une valeur ? */
    public boolean renseigne(Parametre parametre) {
        return switch (parametre) {
            case FAMILLES -> !familles.isEmpty();
            case ACCORDS -> !accords.isEmpty();
            case SEUIL -> seuil.isPresent();
            case TYPES_REPAS -> !typesRepas.isEmpty();
            case TYPES_PLAT -> !typesPlat.isEmpty();
        };
    }

    /** Mêmes paramètres, sans ceux que la stratégie n'admet pas (rien n'est enregistré qui ne sera jamais lu). */
    public ParametresRegle restreintsA(Set<Parametre> admis) {
        return new ParametresRegle(admis.contains(Parametre.FAMILLES) ? familles : Set.of(),
                admis.contains(Parametre.ACCORDS) ? accords : List.of(),
                admis.contains(Parametre.SEUIL) ? seuil : Optional.empty(),
                admis.contains(Parametre.TYPES_REPAS) ? typesRepas : Set.of(),
                admis.contains(Parametre.TYPES_PLAT) ? typesPlat : Set.of());
    }

    private static <C extends java.util.Collection<?>> C borne(C valeurs, Parametre parametre) {
        if (valeurs.size() > VALEURS_MAX) {
            throw ValidationEchouee.surLeChamp(parametre.champ(), TROP_NOMBREUX);
        }
        return valeurs;
    }
}
