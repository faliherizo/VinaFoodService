package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;

import java.util.Objects;

/** Anomalie détectée, nom de son site et état que lui donne son dernier traitement (EF-63). */
public record AnomalieVue(Anomalie anomalie, String nomSite, EtatAnomalie etat) {

    public AnomalieVue {
        Objects.requireNonNull(anomalie, "anomalie");
        Objects.requireNonNull(nomSite, "nomSite");
        Objects.requireNonNull(etat, "etat");
    }
}
