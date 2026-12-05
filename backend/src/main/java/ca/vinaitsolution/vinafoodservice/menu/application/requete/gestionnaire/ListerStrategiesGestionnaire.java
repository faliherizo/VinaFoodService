package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.StrategieVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreStrategies;

import java.util.List;

/** Stratégies de composition offertes par le logiciel et leurs paramètres (VF-08, CA-4) : les mêmes pour tous les tenants. */
public class ListerStrategiesGestionnaire {

    private final RegistreStrategies registre;

    public ListerStrategiesGestionnaire(RegistreStrategies registre) {
        this.registre = registre;
    }

    @ReferentielBorne
    public List<StrategieVue> traiter() {
        return registre.strategies().stream().map(politique -> new StrategieVue(politique.code().valeur(),
                politique.parametresAdmis(), politique.parametresExiges(), politique.bornesSeuil())).toList();
    }
}
