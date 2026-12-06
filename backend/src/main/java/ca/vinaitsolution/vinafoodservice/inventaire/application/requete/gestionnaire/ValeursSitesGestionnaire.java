package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.ValeursSitesRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.StockSiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ValeurSiteVue;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Valeur de l'inventaire complet de chaque site de la portée de lecture (EF-31), par nom ; un site sans mouvement vaut 0 $. */
public class ValeursSitesGestionnaire {

    private final ContexteInventaire contexte;
    private final MouvementsLecture mouvements;

    public ValeursSitesGestionnaire(ContexteInventaire contexte, MouvementsLecture mouvements) {
        this.contexte = contexte;
        this.mouvements = mouvements;
    }

    @ReferentielBorne
    public List<ValeurSiteVue> traiter(ValeursSitesRequete requete) {
        Map<UUID, StockSiteVue> stocks = mouvements.stocks(requete.locataire()).stream()
                .collect(Collectors.toMap(StockSiteVue::siteId, Function.identity()));
        return contexte.sitesLisibles(requete.locataire()).stream().map(site -> {
            StockSiteVue stock = stocks.getOrDefault(site.id(), new StockSiteVue(site.id(), BigDecimal.ZERO, 0));
            return new ValeurSiteVue(site.id(), site.code(), site.nom(), stock.valeur(), stock.nombreDenrees());
        }).sorted(Comparator.comparing(ValeurSiteVue::nom).thenComparing(ValeurSiteVue::code)).toList();
    }
}
