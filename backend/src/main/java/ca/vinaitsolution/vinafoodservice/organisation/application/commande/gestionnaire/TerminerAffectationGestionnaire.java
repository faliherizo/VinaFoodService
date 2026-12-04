package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.TerminerAffectationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.AffectationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;

import java.time.LocalDate;

/**
 * Termine une affectation du partenaire visé (VF-01b, CA-4). Une affectation d'un autre partenaire, ou d'un site hors de la
 * portée d'administration de l'utilisateur, répond 404 : comme à sa création, on n'agit que sur les sites qu'on administre.
 */
public class TerminerAffectationGestionnaire {

    static final String DATE_REQUISE = "organisation.affectation.date-requise";

    private final AffectationRepository affectations;
    private final PorteeUtilisateur portee;

    public TerminerAffectationGestionnaire(AffectationRepository affectations, PorteeUtilisateur portee) {
        this.affectations = affectations;
        this.portee = portee;
    }

    @ModificationConfiguration(domaine = "organisation.affectation.terminer", objet = "affectation")
    public void traiter(TerminerAffectationCommande commande) {
        LocalDate fin = commande.date().orElseThrow(() -> ValidationEchouee.surLeChamp("date", DATE_REQUISE));
        AffectationSite affectation = affectations.charger(commande.locataire(), commande.partenaire(), commande.affectation())
                .filter(trouvee -> portee.autorise(PermissionOrganisation.ADMINISTRER.code(), trouvee.installation().valeur().toString()))
                .orElseThrow(AffectationIntrouvable::new);
        affectations.terminer(affectation.terminer(fin));
    }
}
