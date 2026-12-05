package ca.vinaitsolution.vinafoodservice.cout.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.List;

/** Implémente le port publié : le même chiffrage que l'écran du coût, pour les recettes nommées (ADR 0116, 0121). */
@Component
public class CoutsPubliesAdaptateur implements CoutsPublies {

    private final ChiffrageDesRecettes chiffrage;

    public CoutsPubliesAdaptateur(ChiffrageDesRecettes chiffrage) {
        this.chiffrage = chiffrage;
    }

    @Override
    public List<CoutPublieVue> couts(LocataireId locataire, Demande demande) {
        return chiffrage.chiffrer(locataire, new SiteId(demande.site()), demande.jour(), demande.recettes()).stream()
                .map(CoutsPubliesAdaptateur::publie).toList();
    }

    static CoutPublieVue publie(CoutRecetteVue cout) {
        return new CoutPublieVue(cout.recette().id(), cout.recette().typePlatId(), cout.montants().coutParPortion(),
                cout.montants().estPartiel(), cout.intervalle().map(Enum::name));
    }
}
