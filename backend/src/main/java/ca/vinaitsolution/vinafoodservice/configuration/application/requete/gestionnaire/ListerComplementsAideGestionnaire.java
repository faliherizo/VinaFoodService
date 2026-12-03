package ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.configuration.application.mappeur.ComplementAideVueMappeur;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.ListerComplementsAideRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.ComplementAideVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ComplementAideRepository;

import java.util.List;

/** Compléments d'aide du tenant, par clé d'écran (MT-11, administration). */
public class ListerComplementsAideGestionnaire {

    private final ComplementAideRepository complements;

    public ListerComplementsAideGestionnaire(ComplementAideRepository complements) {
        this.complements = complements;
    }

    /** Bornée par le dépôt : au plus un complément par écran (200). */
    @ReferentielBorne
    public List<ComplementAideVue> traiter(ListerComplementsAideRequete requete) {
        return complements.lister(requete.locataire()).stream().map(ComplementAideVueMappeur::vue).toList();
    }
}
