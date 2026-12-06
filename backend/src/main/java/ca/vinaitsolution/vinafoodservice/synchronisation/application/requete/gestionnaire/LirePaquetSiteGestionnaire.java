package ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.ParametresSynchronisationLecture;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.LirePaquetSiteRequete;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.SourcesPaquetSite;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.PaquetSiteVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.exception.SiteSynchronisationIntrouvable;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.PermissionSynchronisation;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Données d'un site à télécharger sur la tablette (VF-15, ADR 0102) : le site doit être dans la portée de la synchronisation ; les
 * réceptions ne sont jointes qu'à qui reçoit au site, la prise d'inventaire qu'à qui compte au site (moindre privilège).
 */
public class LirePaquetSiteGestionnaire {

    private final SourcesPaquetSite sources;
    private final PorteeUtilisateur portee;
    private final ParametresSynchronisationLecture parametres;
    private final Horloge horloge;

    public LirePaquetSiteGestionnaire(SourcesPaquetSite sources, PorteeUtilisateur portee, ParametresSynchronisationLecture parametres,
                                      Horloge horloge) {
        this.sources = sources;
        this.portee = portee;
        this.parametres = parametres;
        this.horloge = horloge;
    }

    /** @throws SiteSynchronisationIntrouvable si le site est inconnu, d'un autre tenant ou hors de la portée */
    @LectureComposeeBornee(borne = "un site ; ≤ 50 réceptions en cours, motifs de retour du catalogue, une prise (≤ 6 000 lignes)")
    public PaquetSiteVue traiter(LirePaquetSiteRequete requete) {
        LocataireId locataire = requete.locataire();
        String site = requete.siteId().toString();
        if (!portee.autorise(PermissionSynchronisation.SYNCHRONISER.code(), site)) {
            throw new SiteSynchronisationIntrouvable();
        }
        InstallationVue installation = sources.installations().installation(locataire, site)
                .orElseThrow(SiteSynchronisationIntrouvable::new);
        Instant maintenant = horloge.maintenant();
        DureeHorsLigne duree = parametres.duree(locataire).orElse(DureeHorsLigne.PAR_DEFAUT);
        boolean recoit = portee.autorise(ReceptionsHorsLigne.PERMISSION, site);
        return new PaquetSiteVue(new PaquetSiteVue.SiteTelecharge(installation.id(), installation.nom()),
                new PaquetSiteVue.Validite(maintenant, duree.echeance(maintenant), duree.heures()),
                recoit ? sources.receptions().enCours(locataire, site) : List.of(),
                recoit ? motifsEnVigueur(locataire) : List.of(),
                portee.autorise(ComptesHorsLigne.PERMISSION, site) ? sources.comptes().priseEnCours(locataire, site) : Optional.empty());
    }

    private List<MotifRetourVue> motifsEnVigueur(LocataireId locataire) {
        return sources.references().motifsRetour(locataire).stream().filter(MotifRetourVue::estEnVigueur).toList();
    }
}
