package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.identite.application.port.RattachementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ResoudreRattachementRequete;

import java.util.Optional;

/**
 * Compte d'une identité externe (ADR 0036). Au démarrage d'un tenant, personne ne peut encore rattacher l'administrateur initial : le
 * sujet externe que l'éditeur a désigné à l'inscription (MT-01) vaut alors rattachement, chez l'émetteur propre au tenant.
 */
public class ResoudreRattachementGestionnaire {

    private final RattachementLecture rattachements;
    private final RegistreLocataires registre;

    public ResoudreRattachementGestionnaire(RattachementLecture rattachements, RegistreLocataires registre) {
        this.rattachements = rattachements;
        this.registre = registre;
    }

    public Optional<String> traiter(ResoudreRattachementRequete requete) {
        return rattachements.sujetDuCompte(requete.locataire(), requete.identite())
                .or(() -> Optional.of(requete.identite().sujet())
                        .filter(sujet -> registre.estAdministrateurInitial(requete.locataire(), sujet)));
    }
}
