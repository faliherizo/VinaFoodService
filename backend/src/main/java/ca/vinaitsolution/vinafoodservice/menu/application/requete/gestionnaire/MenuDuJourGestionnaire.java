package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesConsultables;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.MenuDuJourRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.CompositionMenuDuJour;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenuDuJourVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SiteConsultableVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FenetreMenuDuJour;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Menu du jour du résident (VF-42, ADR 0170) : sites ouverts du tenant où {@code menu.consulter-jour} vaut (portée, ADR 0101), par
 * nom ; le site demandé ou le premier ; le jour demandé ou aujourd'hui au fuseau du site, dans une fenêtre de ± 7 jours.
 */
public class MenuDuJourGestionnaire {

    private final SitesConsultables sites;
    private final CompositionMenuDuJour composition;
    private final PorteeUtilisateur portee;
    private final Horloge horloge;

    public MenuDuJourGestionnaire(SitesConsultables sites, CompositionMenuDuJour composition, PorteeUtilisateur portee, Horloge horloge) {
        this.sites = Objects.requireNonNull(sites, "sites");
        this.composition = Objects.requireNonNull(composition, "composition");
        this.portee = Objects.requireNonNull(portee, "portee");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * Vide pour un site inconnu, fermé, hors de la portée ou d'un autre tenant (404).
     *
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee un jour hors de la fenêtre
     */
    public Optional<MenuDuJourVue> traiter(MenuDuJourRequete requete) {
        List<SiteConsultableVue> consultables = sites.sites(requete.locataire()).stream().filter(SiteConsultableVue::estOuvert)
                .filter(site -> portee.autorise(PermissionMenu.CONSULTER_JOUR.code(), site.id().toString()))
                .sorted(Comparator.comparing(SiteConsultableVue::nom).thenComparing(site -> site.id().toString())).toList();
        List<MenuDuJourVue.SiteLu> lus = consultables.stream().map(site -> new MenuDuJourVue.SiteLu(site.id(), site.nom())).toList();
        Optional<SiteConsultableVue> site = requete.site()
                .map(demande -> consultables.stream().filter(consultable -> consultable.id().equals(demande)).findFirst())
                .orElseGet(() -> consultables.stream().findFirst());
        if (requete.site().isPresent() && site.isEmpty()) {
            return Optional.empty();
        }
        return Optional.of(new MenuDuJourVue(lus, site.map(lu -> lire(requete, lu))));
    }

    private MenuDuJourVue.Lecture lire(MenuDuJourRequete requete, SiteConsultableVue site) {
        FenetreMenuDuJour fenetre = new FenetreMenuDuJour(LocalDate.ofInstant(horloge.maintenant(), site.fuseau()));
        LocalDate jour = fenetre.jour(requete.jour());
        Optional<List<MenuDuJourVue.RepasDuJour>> repas = composition.repas(requete.locataire(), site.id(), jour);
        return new MenuDuJourVue.Lecture(new MenuDuJourVue.SiteLu(site.id(), site.nom()), new MenuDuJourVue.Jours(jour,
                fenetre.aujourdhui(), fenetre.precedent(jour), fenetre.suivant(jour)), repas.isPresent(), repas.orElse(List.of()));
    }
}
