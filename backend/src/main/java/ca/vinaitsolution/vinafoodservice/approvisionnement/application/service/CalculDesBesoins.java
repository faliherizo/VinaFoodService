package ca.vinaitsolution.vinafoodservice.approvisionnement.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.DenreesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.MenusApprouves;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.PresencesPrevues;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.QuantitesEnAttente;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.RecettesServies;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StocksDisponibles;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BesoinsVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.PresencesPrevuesVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service.CalculBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CompositionRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.IngredientRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MenuDuJour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RapportBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Soldes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SourcesBesoins;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Charge une fois ce que lit le calcul des besoins d'un site (EF-36) — menus approuvés, présences prévues, compositions, denrées,
 * stock et quantités en attente — puis le confie au domaine. Aucune portée n'est vérifiée ici : l'appelant l'a fait.
 */
public class CalculDesBesoins {

    private final Plats plats;
    private final Retranchements retranchements;
    private final CalculBesoins calcul;

    /** Ce que servent les menus : menus approuvés, présences prévues, recettes, denrées. */
    public record Plats(MenusApprouves menus, PresencesPrevues presences, RecettesServies recettes, DenreesApprovisionnement denrees) {
    }

    /** Ce qui se retranche : stock disponible et quantités en attente. */
    public record Retranchements(StocksDisponibles stocks, QuantitesEnAttente enAttente) {
    }

    public CalculDesBesoins(Plats plats, Retranchements retranchements, CalculBesoins calcul) {
        this.plats = plats;
        this.retranchements = retranchements;
        this.calcul = calcul;
    }

    /** Besoins expliqués du site sur la période ; {@code aujourdhui} borne les commandes encore attendues. */
    public BesoinsVue calculer(LocataireId locataire, SiteId site, PeriodeBesoins periode, LocalDate aujourdhui) {
        List<MenuDuJour> menus = plats.menus().menus(locataire, site, periode);
        Set<RecetteId> servies = menus.stream().flatMap(menu -> menu.repas().stream()).flatMap(repas -> repas.recettes().stream())
                .collect(Collectors.toSet());
        Map<RecetteId, CompositionRecette> compositions = servies.isEmpty() ? Map.of()
                : plats.recettes().compositions(locataire, servies);
        Set<DenreeId> denrees = compositions.values().stream().flatMap(recette -> recette.ingredients().stream())
                .map(IngredientRecette::denree).collect(Collectors.toSet());
        Map<DenreeId, ConversionsDenree> conversions = denrees.isEmpty() ? Map.of() : plats.denrees().denrees(locataire, denrees);
        PresencesPrevuesVue presences = plats.presences().prevues(locataire, site, periode);
        RapportBesoins rapport = calcul.calculer(new SourcesBesoins(periode, menus, presences.presences(),
                new SourcesBesoins.Recettes(compositions, conversions), soldes(locataire, site, conversions.keySet(),
                        new QuantitesEnAttente.Echeance(aujourdhui, periode))));
        return new BesoinsVue(rapport, new BesoinsVue.Prevision(presences.strategie(), presences.estDesigne()),
                compositions.values().stream().collect(Collectors.toMap(CompositionRecette::id, CompositionRecette::nom)),
                retranchements.stocks().estTenu());
    }

    private Soldes soldes(LocataireId locataire, SiteId site, Set<DenreeId> denrees, QuantitesEnAttente.Echeance echeance) {
        if (denrees.isEmpty()) {
            return Soldes.AUCUN;
        }
        return new Soldes(retranchements.stocks().disponibles(locataire, site, denrees),
                retranchements.enAttente().enAttente(locataire, site, denrees, echeance));
    }
}
