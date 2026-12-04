package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.List;
import java.util.OptionalInt;

/**
 * Durée proposée pour un cycle et ses facteurs (ADR 0104) : séjour le plus long, cédules en vigueur prises en compte et code de
 * la règle de proposition appliquée.
 */
public record CalageVue(OptionalInt sejourLePlusLong, OptionalInt dureeProposee, List<CeduleCalageVue> cedules, String regle) {

    public CalageVue {
        cedules = List.copyOf(cedules);
    }
}
