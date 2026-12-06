package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.PrevoirPresencesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.PrevisionPresencesVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPrevision;

import java.util.List;
import java.util.Optional;

/**
 * Prévision des présences d'un site sur une période bornée par l'appelant (VF-16, CA-5 à CA-9) : la stratégie choisie par le tenant,
 * appliquée à chaque repas d'un type désigné en vigueur. Sans portée d'utilisateur : l'écran la vérifie avant (gestionnaire de
 * requête), le port publié laisse son lecteur la vérifier (VF-09).
 */
public class PrevisionSite {

    private final SourcesPrevision sources;
    private final TypesPrevision types;
    private final PolitiquesPrevision strategies;
    private final Horloge horloge;

    public PrevisionSite(SourcesPrevision sources, TypesPrevision types, PolitiquesPrevision strategies, Horloge horloge) {
        this.sources = sources;
        this.types = types;
        this.strategies = strategies;
        this.horloge = horloge;
    }

    public PrevisionPresencesVue prevoir(PrevoirPresencesRequete requete) {
        ParametresPrevision parametres = sources.parametres().charger(requete.locataire())
                .orElseGet(() -> ParametresPrevision.parDefaut(requete.locataire()));
        String strategie = parametres.reglage().strategie().code();
        long version = parametres.revision().version().numero();
        Optional<List<TypePrevisionVue>> repas = types.types(requete.locataire(), TypesPrevision.ROLE_REPAS);
        if (repas.isEmpty()) {
            return new PrevisionPresencesVue(strategie, version, false, List.of());
        }
        List<TypePrevisionVue> enVigueur = repas.get().stream().filter(TypePrevisionVue::estEnVigueur).toList();
        CalculPrevisions calcul = CalculPrevisions.charger(sources, requete, parametres.reglage(), horloge);
        return new PrevisionPresencesVue(strategie, version, true,
                calcul.lignes(strategies.strategie(parametres.reglage().strategie()), enVigueur));
    }
}
