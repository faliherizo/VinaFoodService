package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.InventairesPublies;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.AnalysePositions;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.EtatInventairePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.AlerteStock;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * État publié de l'inventaire (VF-25) : pour chaque site, positions et derniers comptes rapprochés au seuil du tenant, par la même
 * analyse que la synthèse du site (valeur, denrées en stock, stock négatif, écart hors seuil).
 */
@Component
public class InventairesPubliesAdaptateur implements InventairesPublies {

    private final LecturesInventaire lectures;

    public InventairesPubliesAdaptateur(LecturesInventaire lectures) {
        this.lectures = lectures;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; par site, ≤ 6 000 positions et derniers comptes")
    public List<EtatInventairePublieVue> etats(LocataireId locataire, Set<UUID> sites) {
        if (sites.size() > SITES_MAX) {
            throw new IllegalArgumentException("au plus " + SITES_MAX + " sites par lecture de l'état de l'inventaire");
        }
        SeuilEcart seuil = new SeuilEcart(lectures.parametresCourants(locataire).seuilEcart());
        return sites.stream().map(site -> etat(locataire, new SiteId(site), seuil)).toList();
    }

    private EtatInventairePublieVue etat(LocataireId locataire, SiteId site, SeuilEcart seuil) {
        AnalysePositions analyse = AnalysePositions.de(lectures.mouvements().positionsDuSite(locataire, site),
                lectures.prises().derniersComptages(locataire, site), seuil);
        return new EtatInventairePublieVue(site.valeur(), analyse.valeur(), analyse.nombreEnStock(),
                analyse.nombre(AlerteStock.STOCK_NEGATIF), analyse.nombre(AlerteStock.ECART_HORS_SEUIL));
    }
}
