package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.port.RotationsSite;
import ca.vinaitsolution.vinafoodservice.menu.application.port.SitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ProposerCalageRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CalageVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CeduleCalageVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCalage;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Calage;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Durée proposée pour le cycle d'un site commençant un jour donné, avec ses facteurs (VF-07b, CA-8, ADR 0104) : séjour le plus
 * long des cédules en vigueur et cédules prises en compte.
 */
public class ProposerCalageGestionnaire {

    static final String SITE_INCONNU = "menu.cycle.site-inconnu";
    static final String DEBUT_REQUIS = "menu.cycle.debut-requis";

    private final SitesMenu sites;
    private final RotationsSite rotations;
    private final PorteeUtilisateur portee;
    private final PolitiqueCalage calage;

    public ProposerCalageGestionnaire(SitesMenu sites, RotationsSite rotations, PorteeUtilisateur portee,
                                      PolitiqueCalage calage) {
        this.sites = sites;
        this.rotations = rotations;
        this.portee = portee;
        this.calage = calage;
    }

    @LectureComposeeBornee(borne = "une date ; cédules du site bornées à 1 000, une par contingent")
    public CalageVue traiter(ProposerCalageRequete requete) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SiteId> site = requete.siteId().map(SiteId::new)
                .filter(id -> portee.autorise(PermissionMenu.LIRE.code(), id.valeur().toString())
                        && sites.estOuvert(requete.locataire(), id));
        if (site.isEmpty()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        if (requete.debut().isEmpty()) {
            erreurs.ajouter("debut", DEBUT_REQUIS);
        }
        erreurs.verifier();
        LocalDate debut = requete.debut().orElseThrow();
        List<CeduleCalageVue> cedules = rotations.rotations(requete.locataire(), site.orElseThrow(), debut);
        Calage evalue = calage.evaluer(cedules.stream().map(CeduleCalageVue::joursPresents).toList());
        return new CalageVue(evalue.sejourLePlusLong(), evalue.dureeProposee(), cedules, calage.regle());
    }
}
