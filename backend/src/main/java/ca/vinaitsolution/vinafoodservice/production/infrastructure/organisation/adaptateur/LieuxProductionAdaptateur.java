package ca.vinaitsolution.vinafoodservice.production.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireLieuxStockage;
import ca.vinaitsolution.vinafoodservice.production.application.port.LieuxProduction;
import ca.vinaitsolution.vinafoodservice.production.application.vue.LieuProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.List;

/** Couche anticorruption vers le port publié des lieux de stockage du module organisation. */
@Component
public class LieuxProductionAdaptateur implements LieuxProduction {

    private final RepertoireLieuxStockage lieux;

    public LieuxProductionAdaptateur(RepertoireLieuxStockage lieux) {
        this.lieux = lieux;
    }

    @Override
    @ReferentielBorne
    public List<LieuProductionVue> lieux(LocataireId locataire, SiteId site) {
        return lieux.lieux(locataire, site.valeur().toString()).stream()
                .map(lieu -> new LieuProductionVue(lieu.id(), lieu.code(), lieu.nom(), lieu.typeId())).toList();
    }
}
