package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import java.util.List;

/**
 * Essai du connecteur (VF-47, ADR 0175) : le document {@code $metadata} ne déclare pas une ou plusieurs collections du profil OData ;
 * elles sont nommées pour que l'administrateur corrige le profil avant la mise en service.
 */
public class CollectionsAbsentes extends EchangeEchoue {

    public static final String CODE = "integration.profil.collections-absentes";

    private final List<String> absentes;

    public CollectionsAbsentes(List<String> absentes) {
        super(CODE);
        this.absentes = List.copyOf(absentes);
    }

    public List<String> absentes() {
        return absentes;
    }
}
