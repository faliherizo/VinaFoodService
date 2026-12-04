package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Calage;

import java.util.Collection;
import java.util.OptionalInt;

/**
 * Calage à la semaine complète : la durée proposée est le plus petit multiple de 7 qui couvre le séjour le plus long ; chaque
 * jour du cycle retombe alors sur le même jour de la semaine.
 */
public final class PolitiqueCalageSemaineComplete implements PolitiqueCalage {

    public static final String REGLE = "SEMAINE_COMPLETE";
    static final int SEMAINE = 7;

    @Override
    public String regle() {
        return REGLE;
    }

    @Override
    public Calage evaluer(Collection<Integer> sejours) {
        OptionalInt plusLong = sejours.stream().mapToInt(Integer::intValue).max();
        if (plusLong.isEmpty()) {
            return Calage.sansCedule();
        }
        int semaines = (plusLong.getAsInt() + SEMAINE - 1) / SEMAINE;
        return new Calage(plusLong, OptionalInt.of(semaines * SEMAINE));
    }
}
