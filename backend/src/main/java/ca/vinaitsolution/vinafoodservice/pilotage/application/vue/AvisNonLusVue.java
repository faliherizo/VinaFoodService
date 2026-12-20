package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

/** Nombre de mes avis d'alertes non lus (VF-56). */
public record AvisNonLusVue(long nonLus) {

    public AvisNonLusVue {
        if (nonLus < 0) {
            throw new IllegalArgumentException("nombre d'avis non lus négatif : " + nonLus);
        }
    }
}
