package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LieuxInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LieuInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.RepertoireLieuxStockage;
import org.springframework.stereotype.Component;

import java.util.List;

/** Couche anticorruption vers le port publié des lieux de stockage du module organisation. */
@Component
public class LieuxInventaireAdaptateur implements LieuxInventaire {

    private final RepertoireLieuxStockage lieux;

    public LieuxInventaireAdaptateur(RepertoireLieuxStockage lieux) {
        this.lieux = lieux;
    }

    @Override
    @ReferentielBorne
    public List<LieuInventaireVue> lieux(LocataireId locataire, SiteId site) {
        return lieux.lieux(locataire, site.valeur().toString()).stream().map(lieu -> new LieuInventaireVue(lieu.id(), lieu.code(), lieu.nom()))
                .toList();
    }
}
