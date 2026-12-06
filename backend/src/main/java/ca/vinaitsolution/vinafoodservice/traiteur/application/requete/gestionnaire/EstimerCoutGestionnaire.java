package ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.EstimerCoutRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EstimationCout;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PorteeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PreparationProposition;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutEstimeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.SiteTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CoutEstime;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.util.Objects;
import java.util.Optional;

/**
 * Coût estimé d'une proposition, sans rien enregistrer, au site (de la portée d'examen) et au jour du service ; le montant n'est
 * rendu qu'à qui lit les coûts du site.
 */
public class EstimerCoutGestionnaire {

    static final String SITE_INCONNU = "traiteur.demande.site-inconnu";
    static final String DATE_REQUISE = "traiteur.demande.date-requise";

    private final PorteeTraiteur portee;
    private final PreparationProposition preparation;
    private final EstimationCout estimation;

    public EstimerCoutGestionnaire(PorteeTraiteur portee, PreparationProposition preparation, EstimationCout estimation) {
        this.portee = Objects.requireNonNull(portee, "portee");
        this.preparation = Objects.requireNonNull(preparation, "preparation");
        this.estimation = Objects.requireNonNull(estimation, "estimation");
    }

    @LectureComposeeBornee(borne = "au plus 30 articles, mets chiffrés par une seule demande de coût")
    public CoutEstimeVue traiter(EstimerCoutRequete requete) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SiteTraiteurVue> site = portee.site(requete.locataire(), requete.siteId(), PermissionTraiteur.EXAMINER);
        if (site.isEmpty()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        if (requete.date().isEmpty()) {
            erreurs.ajouter("date", DATE_REQUISE);
        }
        Optional<Proposition> proposition = preparation.lire(requete.locataire(), requete.proposition(), erreurs);
        erreurs.verifier();
        SiteId lu = new SiteId(site.orElseThrow().id());
        CoutEstime cout = estimation.estimer(requete.locataire(), lu, requete.date().orElseThrow(), proposition.orElseThrow());
        return new CoutEstimeVue(portee.litLesCouts(lu) ? Optional.of(cout.montant()) : Optional.empty(), cout.estPartiel());
    }
}
