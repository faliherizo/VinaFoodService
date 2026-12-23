package ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

/**
 * Découpage d'une liste {@code IN} en lots (VF-87, ressources bornées) : le pilote PostgreSQL refuse plus de 65 535 paramètres liés
 * par requête, et Hibernate en lie un par élément. Un adaptateur dont la liste dépend d'un volume du tenant la lit lot par lot.
 */
public final class DecoupageParLots {

    /** Taille de lot par défaut : loin de la limite du pilote. */
    public static final int TAILLE = 1_000;

    /**
     * Ordre de {@code order by} sur une colonne {@code uuid} de PostgreSQL : octets non signés de gauche à droite. L'ordre naturel de
     * {@link UUID} compare des {@code long} signés et diffère dès que le bit de poids fort d'une moitié est posé.
     */
    public static final Comparator<UUID> ORDRE_UUID = Comparator.comparing(UUID::getMostSignificantBits, Long::compareUnsigned)
            .thenComparing(UUID::getLeastSignificantBits, Long::compareUnsigned);

    private DecoupageParLots() {
    }

    /** Lots de {@value #TAILLE} éléments au plus ; voir {@link #lots(Collection, int)}. */
    public static <T> List<List<T>> lots(Collection<T> elements) {
        return lots(elements, TAILLE);
    }

    /**
     * Éléments distincts (le premier rencontré est retenu), dans l'ordre d'itération, en lots consécutifs d'au plus {@code taille}
     * éléments ; aucun lot si la collection est vide.
     *
     * @throws IllegalArgumentException si {@code taille} n'est pas positive
     */
    public static <T> List<List<T>> lots(Collection<T> elements, int taille) {
        if (taille < 1) {
            throw new IllegalArgumentException("Taille de lot non positive : " + taille);
        }
        List<T> distincts = elements.stream().distinct().toList();
        return IntStream.iterate(0, debut -> debut < distincts.size(), debut -> debut + taille)
                .mapToObj(debut -> distincts.subList(debut, Math.min(debut + taille, distincts.size()))).toList();
    }
}
