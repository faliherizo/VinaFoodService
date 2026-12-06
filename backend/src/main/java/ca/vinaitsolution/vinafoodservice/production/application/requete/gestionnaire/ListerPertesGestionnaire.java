package ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.production.application.critere.CriteresPertes;
import ca.vinaitsolution.vinafoodservice.production.application.port.CoutsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresLecture;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ListerPertesRequete;
import ca.vinaitsolution.vinafoodservice.production.application.service.SiteLisible;
import ca.vinaitsolution.vinafoodservice.production.application.vue.PerteVue;

import java.util.Objects;

/**
 * Pertes en vigueur d'un site sur une période d'au plus 31 jours (EF-46, EF-50). La valeur n'est rendue qu'à qui lit les coûts
 * du site ({@value CoutsProduction#PERMISSION_LECTURE}) : un chef sans cette permission voit les quantités, pas les montants.
 */
public class ListerPertesGestionnaire {

    static final String PERIODE_INVALIDE = "production.periode-invalide";
    static final int JOURS_MAX = 31;

    private final RegistresLecture registres;
    private final SiteLisible site;
    private final PorteeUtilisateur portee;

    public ListerPertesGestionnaire(RegistresLecture registres, SiteLisible site, PorteeUtilisateur portee) {
        this.registres = Objects.requireNonNull(registres, "registres");
        this.site = Objects.requireNonNull(site, "site");
        this.portee = Objects.requireNonNull(portee, "portee");
    }

    public Page<PerteVue> traiter(ListerPertesRequete requete) {
        CriteresPertes criteres = requete.criteres();
        if (criteres.au().isBefore(criteres.du()) || criteres.au().isAfter(criteres.du().plusDays(JOURS_MAX - 1L))) {
            throw ValidationEchouee.surLeChamp("au", PERIODE_INVALIDE);
        }
        site.verifier(requete.locataire(), criteres.site());
        Page<PerteVue> pertes = registres.pertes(requete.locataire(), criteres, requete.pagination());
        boolean montantsLisibles = portee.autorise(CoutsProduction.PERMISSION_LECTURE, criteres.site().valeur().toString())
                && portee.detient(CoutsProduction.PERMISSION_LECTURE);
        return montantsLisibles ? pertes : pertes.convertir(PerteVue::sansMontant);
    }
}
