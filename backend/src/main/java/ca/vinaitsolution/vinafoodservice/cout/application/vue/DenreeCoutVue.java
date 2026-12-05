package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.ConversionsDenree;

import java.util.Objects;
import java.util.UUID;

/** Denrée vue du coût (couche anticorruption) : nom, unité principale et conversions vers elle (ADR 0108). */
public record DenreeCoutVue(UUID id, String nom, ConversionsDenree conversions) {

    public DenreeCoutVue {
        Objects.requireNonNull(conversions, "conversions");
    }

    public UUID unitePrincipaleId() {
        return conversions.unitePrincipale();
    }
}
