package ca.vinaitsolution.vinafoodservice.tarification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ContratLecture;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.requete.LireContratRequete;
import ca.vinaitsolution.vinafoodservice.tarification.application.service.VisibiliteTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ContratDetailVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;

import java.util.Optional;
import java.util.Set;

/**
 * Fiche d'un contrat : sites, prix convenus, état au jour et version (VF-03, CA-13) ; vide s'il est inconnu, d'un autre tenant ou ne
 * dessert aucun site du périmètre de l'utilisateur (ADR 0139).
 */
public class LireContratGestionnaire {

    private final ContratLecture lecture;
    private final PorteeTarification portee;
    private final VisibiliteTarification visibilite;
    private final Horloge horloge;

    public LireContratGestionnaire(ContratLecture lecture, PorteeTarification portee, VisibiliteTarification visibilite,
                                   Horloge horloge) {
        this.lecture = lecture;
        this.portee = portee;
        this.visibilite = visibilite;
        this.horloge = horloge;
    }

    /** @throws ca.vinaitsolution.vinafoodservice.tarification.domaine.exception.TarificationHorsPortee pour un fournisseur */
    public Optional<ContratDetailVue> traiter(LireContratRequete requete) {
        Optional<Set<SiteId>> sites = visibilite.sitesDesContrats(portee.perimetre(PermissionTarification.LIRE));
        return lecture.contrat(requete.locataire(), requete.contrat(), horloge.aujourdhui()).filter(fiche -> VisibiliteTarification
                .voitUnDe(sites, fiche.contrat().siteIds().stream().map(SiteId::new).toList()));
    }
}
