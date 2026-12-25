package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.production.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MetsServiVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PertesValorisees;
import ca.vinaitsolution.vinafoodservice.production.application.port.ProductionPubliee;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PertesAgregeesVue;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

/** Portions servies et pertes en vigueur, publiées par la production, sur les sites et la période demandés. */
@Component
public class ProductionPilotageAdaptateur implements ProductionPilotage {

    private final ProductionPubliee production;

    public ProductionPilotageAdaptateur(ProductionPubliee production) {
        this.production = production;
    }

    @Override
    public List<MetsServiVue> servis(LocataireId locataire, CriteresFenetre fenetre) {
        return production.portionsServies(locataire, fenetre(fenetre)).stream()
                .map(servi -> new MetsServiVue(servi.siteId(), servi.typeRepasId(), servi.recetteId(), servi.nomMets(), servi.portions()))
                .toList();
    }

    @Override
    public List<PerteObjetVue> pertes(LocataireId locataire, CriteresFenetre fenetre) {
        return production.pertes(locataire, fenetre(fenetre)).stream().map(ProductionPilotageAdaptateur::perte).toList();
    }

    static PerteObjetVue perte(PertesAgregeesVue pertes) {
        return new PerteObjetVue(pertes.lieu().siteId(), pertes.lieu().typeRepasId(), pertes.objet().id(), pertes.objet().nom(),
                new PertesValorisees(pertes.valeur().somme(), pertes.portions(), pertes.valeur().estPartielle(),
                        pertes.valeur().nonValorisees()), new PerteObjetVue.Classement(pertes.classement().categorieId(),
                pertes.classement().causeId()));
    }

    private static ProductionPubliee.Fenetre fenetre(CriteresFenetre fenetre) {
        return new ProductionPubliee.Fenetre(fenetre.sites(), fenetre.periode().debut(), fenetre.periode().fin(), fenetre.exclus().stream()
                .map(repas -> new ProductionPubliee.RepasExclu(repas.site(), repas.jour(), repas.typeRepas())).collect(Collectors.toSet()));
    }
}
