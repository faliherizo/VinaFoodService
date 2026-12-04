package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.CreerCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.RotationsSite;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CeduleCalageVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCalage;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.NomCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Crée le cycle de menus d'un site ouvert du tenant et de la portée de l'utilisatrice (VF-07b, CA-6) ; sa durée doit couvrir le
 * séjour le plus long des cédules en vigueur au premier jour (CA-7, EF-17). Toutes les erreurs sont rendues ensemble, par champ.
 */
public class CreerCycleGestionnaire {

    static final String SITE_INCONNU = "menu.cycle.site-inconnu";
    static final String DEBUT_REQUIS = "menu.cycle.debut-requis";
    static final String DUREE_INFERIEURE_AU_SEJOUR = "menu.cycle.duree-inferieure-au-sejour";

    private final Services services;
    private final SitesMenu sites;
    private final RotationsSite rotations;
    private final PorteeUtilisateur portee;

    /** Dépôt des cycles, générateur d'identifiants et stratégie de calage injectée (ADR 0104). */
    public record Services(CycleMenusRepository cycles, GenerateurIdentifiant generateur, PolitiqueCalage calage) {
    }

    public CreerCycleGestionnaire(Services services, SitesMenu sites, RotationsSite rotations, PorteeUtilisateur portee) {
        this.services = services;
        this.sites = sites;
        this.rotations = rotations;
        this.portee = portee;
    }

    public CycleId traiter(CreerCycleCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<NomCycle> nom = erreurs.champ(() -> new NomCycle(commande.nom()));
        Optional<DureeCycle> duree = erreurs.champ(() -> new DureeCycle(commande.periode().dureeJours()));
        Optional<LocalDate> debut = commande.periode().debut();
        if (debut.isEmpty()) {
            erreurs.ajouter("debut", DEBUT_REQUIS);
        }
        Optional<SiteId> site = commande.siteId().map(SiteId::new).filter(id -> estAccessible(commande.locataire(), id));
        if (site.isEmpty()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        if (site.isPresent() && duree.isPresent() && debut.isPresent()
                && !services.calage().estCale(duree.get(), sejours(commande.locataire(), site.get(), debut.get()))) {
            erreurs.ajouter("dureeJours", DUREE_INFERIEURE_AU_SEJOUR);
        }
        erreurs.verifier();
        CycleMenus cycle = CycleMenus.brouillon(new CycleId(services.generateur().nouveau()), commande.locataire(),
                new CycleMenus.Planification(site.orElseThrow(), nom.orElseThrow(), duree.orElseThrow(), debut.orElseThrow()));
        services.cycles().ajouter(cycle);
        return cycle.id();
    }

    private List<Integer> sejours(LocataireId locataire, SiteId site, LocalDate debut) {
        return rotations.rotations(locataire, site, debut).stream().map(CeduleCalageVue::joursPresents).toList();
    }

    private boolean estAccessible(LocataireId locataire, SiteId site) {
        return portee.autorise(PermissionMenu.ECRIRE.code(), site.valeur().toString()) && sites.estOuvert(locataire, site);
    }
}
