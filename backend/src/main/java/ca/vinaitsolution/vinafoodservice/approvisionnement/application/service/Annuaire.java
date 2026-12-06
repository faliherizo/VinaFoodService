package ca.vinaitsolution.vinafoodservice.approvisionnement.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.FournisseursApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.SitesApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.FournisseurVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SiteVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Noms du site et du fournisseur d'une commande, résolus à la lecture par l'organisation ; une page lit chaque nom une fois. */
public record Annuaire(SitesApprovisionnement sites, FournisseursApprovisionnement fournisseurs) {

    public CommandeDetailVue nommer(LocataireId locataire, CommandeDetailVue commande) {
        return commande.nommee(site(locataire, commande.commande().destination().siteId()),
                fournisseur(locataire, commande.commande().destination().fournisseurId()));
    }

    /** Résolution mémorisée le temps d'une page. */
    public Memoire memoire(LocataireId locataire) {
        return new Memoire(locataire, new HashMap<>(), new HashMap<>());
    }

    /** Noms déjà résolus pour une page de commandes. */
    public final class Memoire {

        private final LocataireId locataire;
        private final Map<UUID, Optional<String>> nomsSites;
        private final Map<UUID, Optional<String>> nomsFournisseurs;

        private Memoire(LocataireId locataire, Map<UUID, Optional<String>> nomsSites, Map<UUID, Optional<String>> nomsFournisseurs) {
            this.locataire = locataire;
            this.nomsSites = nomsSites;
            this.nomsFournisseurs = nomsFournisseurs;
        }

        public CommandeVue nommer(CommandeVue commande) {
            CommandeVue.Destination destination = commande.destination();
            return commande.nommee(nomsSites.computeIfAbsent(destination.siteId(), id -> site(locataire, id)),
                    nomsFournisseurs.computeIfAbsent(destination.fournisseurId(), id -> fournisseur(locataire, id)));
        }
    }

    private Optional<String> site(LocataireId locataire, UUID site) {
        return sites.site(locataire, new SiteId(site)).map(SiteVue::nom);
    }

    private Optional<String> fournisseur(LocataireId locataire, UUID fournisseur) {
        return fournisseurs.fournisseur(locataire, new FournisseurId(fournisseur)).map(FournisseurVue::nom);
    }
}
