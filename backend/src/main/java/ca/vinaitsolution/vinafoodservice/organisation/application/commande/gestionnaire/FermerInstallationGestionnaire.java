package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.FermerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.AffectationSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.AffectationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.service.FermetureSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;

import java.util.List;

/**
 * Ferme un site à une date (MT-03) et termine ce jour-là les affectations ouvertes de ses prestataires (VF-01d) ; refuse une
 * fermeture qu'une affectation dépasse déjà. La fermeture ne porte pas de version lue : elle avance la révision du site, si bien
 * qu'une modification préparée avant elle est refusée (ADR 0040). Site et affectations s'écrivent dans la même transaction que
 * le journal de configuration.
 */
public class FermerInstallationGestionnaire {

    private final InstallationRepository installations;
    private final AffectationRepository affectations;
    private final Horloge horloge;
    private final PorteeUtilisateur portee;

    public FermerInstallationGestionnaire(InstallationRepository installations, AffectationRepository affectations, Horloge horloge,
                                          PorteeUtilisateur portee) {
        this.installations = installations;
        this.affectations = affectations;
        this.horloge = horloge;
        this.portee = portee;
    }

    @ModificationConfiguration(domaine = "organisation.installation.fermer", objet = "installation")
    public void traiter(FermerInstallationCommande commande) {
        Installation installation = installations.charger(commande.locataire(), commande.installation())
                .filter(trouvee -> portee.autorise(PermissionOrganisation.ADMINISTRER.code(), trouvee.id().valeur().toString()))
                .orElseThrow(InstallationIntrouvable::new);
        VersionAgregat versionLue = installation.revision().version();
        installation.fermer(commande.date(), new Modification(versionLue, commande.auteur(), horloge.maintenant()));
        List<AffectationSite> aTerminer = FermetureSite.affectationsATerminer(commande.date(),
                affectations.duSite(commande.locataire(), installation.id()));
        installations.mettreAJour(installation, versionLue);
        aTerminer.forEach(affectations::terminer);
    }
}
