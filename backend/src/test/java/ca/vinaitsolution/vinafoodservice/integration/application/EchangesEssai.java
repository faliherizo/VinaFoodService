package ca.vinaitsolution.vinafoodservice.integration.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.application.port.CibleListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.application.port.FournisseursConnectables;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ConnecteursDisponibles;
import ca.vinaitsolution.vinafoodservice.integration.application.service.ExpeditionBons;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SuiviEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.TirageListesPrix;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FournisseurConnectableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixAppliqueeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ListePrixRecueVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ListeHotesAutorises;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.doublure.ConnecteurFournisseurEssai;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesFabrique;
import ca.vinaitsolution.vinafoodservice.integration.doublure.EchangesMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Assemblage d'essai des échanges fournisseurs (VF-28) : doublures en mémoire, stratégies d'essai, portée réglable. */
final class EchangesEssai {

    static final Pagination PREMIERE = new Pagination(1, 20);

    final EchangesMemoire memoire = new EchangesMemoire();
    final HorlogeReglable horloge = new HorlogeReglable(EchangesFabrique.LE);
    final ConnecteurFournisseurEssai strategie = new ConnecteurFournisseurEssai("rest-json", true);
    final ConnecteurFournisseurEssai fictive = new ConnecteurFournisseurEssai("demonstration", false);
    final ConnecteursDisponibles disponibles = new ConnecteursDisponibles(List.of(strategie, fictive));
    private final Map<String, Optional<Set<UUID>>> restrictions = new HashMap<>();
    private final FournisseurId connu = EchangesFabrique.fournisseur();
    private final List<ListePrixRecueVue> recues = new ArrayList<>();
    /** Événements publiés par l'expédition des bons (VF-92). */
    final List<EvenementDomaine> publies = new ArrayList<>();
    private ListePrixAppliqueeVue appliquee = new ListePrixAppliqueeVue(UUID.randomUUID(), "APPLIQUEE", 2, 0, 0);
    private Optional<ExceptionMetier> refus = Optional.empty();

    FournisseurId fournisseurConnu() {
        return connu;
    }

    /** La permission ne vaut que pour ces sites (aucun : permission non détenue). */
    void restreindre(String permission, UUID... sites) {
        restrictions.put(permission, Optional.of(Set.of(sites)));
    }

    PorteeEchanges portee() {
        PorteeUtilisateur portee = permission -> restrictions.getOrDefault(permission, Optional.empty());
        return new PorteeEchanges(portee);
    }

    FournisseursConnectables fournisseurs() {
        FournisseurConnectableVue vue = new FournisseurConnectableVue(connu.valeur(), "FRN-ESSAI", "Fournisseur fictif");
        return new FournisseursConnectables() {
            @Override
            public List<FournisseurConnectableVue> fournisseurs(LocataireId locataire) {
                return List.of(vue);
            }

            @Override
            public Optional<FournisseurConnectableVue> fournisseur(LocataireId locataire, FournisseurId fournisseur) {
                return Optional.of(vue).filter(trouve -> trouve.id().equals(fournisseur.valeur()));
            }
        };
    }

    void autoriserHote(LocataireId locataire) {
        memoire.enregistrer(ListeHotesAutorises.vide(locataire).remplacer(EchangesFabrique.hotes(), EchangesFabrique.modification(0)),
                VersionAgregat.INITIALE);
    }

    void appliquer(ListePrixAppliqueeVue liste) {
        appliquee = liste;
    }

    void refuser(ExceptionMetier exception) {
        refus = Optional.of(exception);
    }

    List<ListePrixRecueVue> recues() {
        return List.copyOf(recues);
    }

    CibleListesPrix cible() {
        return (locataire, liste) -> {
            recues.add(liste);
            if (refus.isPresent()) {
                throw refus.get();
            }
            return appliquee;
        };
    }

    SuiviEchanges suivi() {
        return new SuiviEchanges(memoire, memoire, horloge, PolitiqueResilience.PAR_DEFAUT);
    }

    TirageListesPrix tirage() {
        return new TirageListesPrix(disponibles, cible(), suivi(), new TirageListesPrix.Planning(memoire, horloge));
    }

    ExpeditionBons expedition() {
        return new ExpeditionBons(memoire, memoire, disponibles, new ExpeditionBons.Suivi(suivi(), horloge, publies::add));
    }
}
