package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.InventairesPublies;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.AnalysePositions;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DernierComptageVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.EtatInventairePublieVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.AlerteStock;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * État publié de l'inventaire (VF-25) : pour chaque site, positions et derniers comptes rapprochés au seuil du tenant, par la même
 * analyse que la synthèse du site (valeur, denrées en stock, stock négatif, écart hors seuil) ; positions et comptes de tous les sites
 * sont lus en une requête chacun (VF-34b, ADR 0163).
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
        Set<SiteId> lus = sites.stream().map(SiteId::new).collect(Collectors.toSet());
        Map<SiteId, List<PositionVue>> positions = lectures.mouvements().positionsDesSites(locataire, lus);
        Map<SiteId, List<DernierComptageVue>> comptages = lectures.prises().derniersComptagesDesSites(locataire, lus);
        return sites.stream().map(SiteId::new).map(site -> etat(site, AnalysePositions.de(positions.getOrDefault(site, List.of()),
                comptages.getOrDefault(site, List.of()), seuil))).toList();
    }

    private static EtatInventairePublieVue etat(SiteId site, AnalysePositions analyse) {
        return new EtatInventairePublieVue(site.valeur(), analyse.valeur(), analyse.nombreEnStock(),
                analyse.nombre(AlerteStock.STOCK_NEGATIF), analyse.nombre(AlerteStock.ECART_HORS_SEUIL));
    }
}
