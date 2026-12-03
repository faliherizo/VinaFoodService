package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur;

import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/** Codes de modules (minuscules seulement) ↔ liste séparée par des virgules, forme échangée avec la colonne {@code modules_inactifs}. */
public final class ListeModulesMappeur {

    private static final String SEPARATEUR = ",";

    private ListeModulesMappeur() {
    }

    /** Liste stockée → codes ; une liste vide donne un ensemble vide. */
    public static Set<String> codes(String liste) {
        return Arrays.stream(liste.split(SEPARATEUR)).filter(code -> !code.isBlank()).collect(Collectors.toUnmodifiableSet());
    }

    /** Codes → liste triée (stockage stable). */
    public static String liste(Collection<String> codes) {
        return codes.stream().sorted().collect(Collectors.joining(SEPARATEUR));
    }
}
