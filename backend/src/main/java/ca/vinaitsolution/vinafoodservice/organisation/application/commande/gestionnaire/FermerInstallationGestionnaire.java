package ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.FermerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.InstallationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PermissionOrganisation;

public class FermerInstallationGestionnaire {

    private final InstallationRepository installations;
    private final PorteeUtilisateur portee;

    public FermerInstallationGestionnaire(InstallationRepository installations, PorteeUtilisateur portee) {
        this.installations = installations;
        this.portee = portee;
    }

    @ModificationConfiguration(domaine = "organisation.installation.fermer", objet = "installation")
    public void traiter(FermerInstallationCommande commande) {
        Installation installation = installations.charger(commande.locataire(), commande.installation())
                .filter(trouvee -> portee.autorise(PermissionOrganisation.ADMINISTRER.code(), trouvee.id().valeur().toString()))
                .orElseThrow(InstallationIntrouvable::new);
        installation.fermer(commande.date());
        installations.mettreAJour(installation);
    }
}
