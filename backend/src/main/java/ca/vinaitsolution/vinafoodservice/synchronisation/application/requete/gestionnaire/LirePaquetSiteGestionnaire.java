package ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.MotifRetourVue;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsHorsLigne;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.service.SourcesRegistresSite;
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
import java.util.UUID;

/**
 * Données d'un site à télécharger sur la tablette (VF-15, VF-40 ; ADR 0102, 0168) : le site doit être dans la portée de la
 * synchronisation ; les réceptions ne sont jointes qu'à qui reçoit au site, la prise d'inventaire qu'à qui compte au site, chaque
 * registre qu'à qui peut y écrire (moindre privilège).
 */
public class LirePaquetSiteGestionnaire {

    /** Borne de la lecture composée : chaque bloc est borné par son port. */
    public static final String BORNE = "un site ; ≤ 50 réceptions en cours, motifs de retour, une prise (≤ 6 000 lignes) ; lieux du site, "
            + "journée (≤ 1 000 productions), ≤ 200 inscriptions de congélation, ≤ 500 denrées en stock";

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
    @LectureComposeeBornee(borne = BORNE)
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
                portee.autorise(ComptesHorsLigne.PERMISSION, site) ? sources.comptes().priseEnCours(locataire, site) : Optional.empty(),
                registres(locataire, requete.siteId()));
    }

    /** Chaque registre n'est joint qu'à qui peut y écrire au site (moindre privilège, ADR 0168). */
    private PaquetSiteVue.Registres registres(LocataireId locataire, UUID siteId) {
        String site = siteId.toString();
        SourcesRegistresSite registres = sources.registres();
        boolean produit = portee.autorise(RegistresProductionHorsLigne.PERMISSION, site);
        boolean ecritInventaire = portee.autorise(LotsHorsLigne.PERMISSION, site);
        boolean tientCongelation = portee.autorise(CongelationsHorsLigne.PERMISSION, site)
                && portee.autorise(CongelationsHorsLigne.PERMISSION_LECTURE, site);
        return new PaquetSiteVue.Registres(produit || ecritInventaire ? registres.lieux().lieux(locataire, site) : List.of(),
                produit ? Optional.of(registres.production().journee(locataire, site, horloge.aujourdhui())) : Optional.empty(),
                tientCongelation ? Optional.of(registres.congelations().registre(locataire, site)) : Optional.empty(),
                ecritInventaire ? Optional.of(registres.lots().denrees(locataire, site)) : Optional.empty());
    }

    private List<MotifRetourVue> motifsEnVigueur(LocataireId locataire) {
        return sources.references().motifsRetour(locataire).stream().filter(MotifRetourVue::estEnVigueur).toList();
    }
}
