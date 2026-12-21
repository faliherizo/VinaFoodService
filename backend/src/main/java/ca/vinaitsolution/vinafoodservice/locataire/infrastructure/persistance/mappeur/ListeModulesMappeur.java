package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur;

import java.util.Arrays;
import java.util.Collection;
import java.util.Set;
import java.util.stream.Collectors;

/** Codes de modules ↔ colonne {@code modules_inactifs}. */
public final class ListeModulesMappeur {

    private ListeModulesMappeur() {
    }

    /** Colonne → codes ; vide : aucun module désactivé. */
    public static Set<String> codes(String[] colonne) {
        return Arrays.stream(colonne).collect(Collectors.toUnmodifiableSet());
    }

    /** Codes → colonne triée (stockage stable). */
    public static String[] colonne(Collection<String> codes) {
        return codes.stream().sorted().toArray(String[]::new);
    }
}
