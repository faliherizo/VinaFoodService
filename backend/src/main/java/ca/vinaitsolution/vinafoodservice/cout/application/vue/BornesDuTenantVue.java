package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.util.List;
import java.util.Objects;

/**
 * Bornes des types de plat bornés et devise de tenue du tenant dans laquelle elles s'expriment (VF-88) : le coût par portion, dans
 * cette devise, est classé contre elles.
 */
public record BornesDuTenantVue(String devise, List<BornesIntervalleVue> bornes) {

    public BornesDuTenantVue {
        Objects.requireNonNull(devise, "devise");
        bornes = List.copyOf(bornes);
    }
}
