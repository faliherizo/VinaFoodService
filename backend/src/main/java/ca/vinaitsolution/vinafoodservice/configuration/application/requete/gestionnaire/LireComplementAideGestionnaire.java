package ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.configuration.application.mappeur.ComplementAideVueMappeur;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.LireComplementAideRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.ComplementAideVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ComplementAideRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.CleEcran;

import java.util.Optional;

/** Complément d'aide d'un écran pour toute session du tenant (MT-11, règle 8) ; aucun : vide (l'aide de l'éditeur suffit). */
public class LireComplementAideGestionnaire {

    private final ComplementAideRepository complements;

    public LireComplementAideGestionnaire(ComplementAideRepository complements) {
        this.complements = complements;
    }

    public Optional<ComplementAideVue> traiter(LireComplementAideRequete requete) {
        return complements.charger(requete.locataire(), new CleEcran(requete.cle())).map(ComplementAideVueMappeur::vue);
    }
}
