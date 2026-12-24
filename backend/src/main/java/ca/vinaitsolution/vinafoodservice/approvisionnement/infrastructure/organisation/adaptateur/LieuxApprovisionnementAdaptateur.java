package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.LieuxApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LieuReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireLieuxStockage;
import org.springframework.stereotype.Component;

import java.util.List;

/** Lieux de stockage vus de l'approvisionnement (VF-91) : ceux que l'organisation publie pour le site, sans leur type. */
@Component
public class LieuxApprovisionnementAdaptateur implements LieuxApprovisionnement {

    private final RepertoireLieuxStockage repertoire;

    public LieuxApprovisionnementAdaptateur(RepertoireLieuxStockage repertoire) {
        this.repertoire = repertoire;
    }

    @Override
    public List<LieuReceptionVue> lieux(LocataireId locataire, SiteId site) {
        return repertoire.lieux(locataire, site.valeur().toString()).stream()
                .map(lieu -> new LieuReceptionVue(lieu.id(), lieu.code(), lieu.nom())).toList();
    }
}
