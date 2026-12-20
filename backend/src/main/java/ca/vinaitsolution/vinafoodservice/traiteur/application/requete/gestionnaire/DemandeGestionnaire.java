package ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsServiceLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DemandesLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.DemandeRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PorteeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutServiceVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DemandeExamineeVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.util.Optional;

/**
 * Détail d'une demande d'un site de la portée de lecture (sinon 404) : proposition, journal, nom affiché du demandeur et, une fois
 * servie, coût de revient et imputation (ADR 0176) ; coût estimé et montants du coût de revient ne sont rendus qu'à qui lit les
 * coûts du site.
 */
public class DemandeGestionnaire {

    private final DemandesLecture demandes;
    private final PorteeTraiteur portee;
    private final AnnuaireAuteurs annuaire;
    private final CoutsServiceLecture couts;

    public DemandeGestionnaire(DemandesLecture demandes, PorteeTraiteur portee, AnnuaireAuteurs annuaire, CoutsServiceLecture couts) {
        this.demandes = demandes;
        this.portee = portee;
        this.annuaire = annuaire;
        this.couts = couts;
    }

    @LectureComposeeBornee(borne = "une demande : au plus 30 articles proposés, 50 étapes et un coût de service")
    public DemandeExamineeVue traiter(DemandeRequete requete) {
        DemandeDetailVue detail = demandes.detail(requete.locataire(), requete.demande())
                .filter(lue -> portee.autorise(PermissionTraiteur.LIRE, new SiteId(lue.demande().siteId())))
                .orElseThrow(DemandeIntrouvable::new);
        boolean litLesCouts = portee.litLesCouts(new SiteId(detail.demande().siteId()));
        DemandeDetailVue visible = litLesCouts ? detail
                : new DemandeDetailVue(detail.demande(), detail.proposition(), Optional.empty(), detail.historique());
        Optional<CoutServiceVue> service = couts.du(requete.locataire(), requete.demande())
                .map(cout -> litLesCouts ? cout : cout.sansMontants());
        return new DemandeExamineeVue(visible, annuaire.nomAffiche(requete.locataire(), new Acteur(detail.demande().depot().demandeur())),
                service);
    }
}
