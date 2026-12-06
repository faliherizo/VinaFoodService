package ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DemandesLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.SitesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.MesDemandesRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.MaDemandeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.SiteTraiteurVue;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** « Mes demandes » : les demandes de la personne authentifiée seulement (ADR 0101), avec le nom de leur site. */
public class MesDemandesGestionnaire {

    private final DemandesLecture demandes;
    private final SitesTraiteur sites;

    public MesDemandesGestionnaire(DemandesLecture demandes, SitesTraiteur sites) {
        this.demandes = demandes;
        this.sites = sites;
    }

    public Page<MaDemandeVue> traiter(MesDemandesRequete requete) {
        Map<UUID, String> noms = sites.sites(requete.locataire()).stream()
                .collect(Collectors.toMap(SiteTraiteurVue::id, SiteTraiteurVue::nom));
        return demandes.duDemandeur(requete.locataire(), requete.demandeur(), requete.pagination())
                .convertir(demande -> new MaDemandeVue(demande, noms.getOrDefault(demande.siteId(), "")));
    }
}
