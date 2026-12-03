package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;
import ca.vinaitsolution.vinafoodservice.referentiel.infrastructure.persistance.enregistrement.TypeIdentifiantEnregistrement;

import java.util.Optional;

/** Enregistrement → vue de lecture (aucun agrégat chargé pour lire). */
public final class TypeIdentifiantVueMappeur {

    private TypeIdentifiantVueMappeur() {
    }

    public static TypeIdentifiantVue vue(TypeIdentifiantEnregistrement ligne) {
        return new TypeIdentifiantVue(ligne.id(), ligne.code(), ligne.libelles(), ligne.portee(),
                ligne.algorithmeValidation(), Optional.ofNullable(ligne.parametreValidation()), ligne.sensibilite(),
                ligne.caracteresVisibles(), ligne.estUnique(), ligne.exigeMotifDemasquage(), ligne.estActif(),
                Optional.ofNullable(ligne.justificationActivation()));
    }
}
