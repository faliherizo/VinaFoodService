package ca.vinaitsolution.vinafoodservice.locataire.application.vue;

import java.math.BigDecimal;
import java.util.Map;

/** Tarif d'une offre (MT-10 c) : abonnement, licence en sus, prix par module optionnel. */
public record TarifVue(BigDecimal abonnement, BigDecimal licenceEnSus, Map<String, BigDecimal> modules) {

    public TarifVue {
        modules = Map.copyOf(modules);
    }
}
