package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.LicencesActives;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import org.springframework.stereotype.Component;

/** Licences nommées utilisées par un tenant (MT-10 b) : le décompte de ses utilisateurs actifs, lu dans sa propre portée. */
@Component
public class LicencesActivesAdaptateur implements LicencesActives {

    private final UtilisateurRepository utilisateurs;

    public LicencesActivesAdaptateur(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @Override
    public long actives(LocataireId locataire) {
        return utilisateurs.compterActifs(locataire);
    }
}
