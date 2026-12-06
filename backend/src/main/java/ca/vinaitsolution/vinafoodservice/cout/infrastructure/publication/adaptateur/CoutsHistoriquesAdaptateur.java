package ca.vinaitsolution.vinafoodservice.cout.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsDateesCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsHistoriques;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutPublieVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.List;

/** Implémente le port publié des coûts datés : la version en vigueur au jour de la version, chiffrée aux prix du jour des prix. */
@Component
public class CoutsHistoriquesAdaptateur implements CoutsHistoriques {

    private final CompositionsDateesCout compositions;
    private final ChiffrageDesRecettes chiffrage;

    public CoutsHistoriquesAdaptateur(CompositionsDateesCout compositions, ChiffrageDesRecettes chiffrage) {
        this.compositions = compositions;
        this.chiffrage = chiffrage;
    }

    @Override
    public List<CoutPublieVue> couts(LocataireId locataire, Demande demande) {
        if (demande.recettes().isEmpty()) {
            return List.of();
        }
        return chiffrage.chiffrerCompositions(locataire, new SiteId(demande.site()), demande.jourPrix(),
                compositions.enVigueur(locataire, demande.recettes(), demande.jourVersion())).stream()
                .map(CoutsPubliesAdaptateur::publie).toList();
    }
}
