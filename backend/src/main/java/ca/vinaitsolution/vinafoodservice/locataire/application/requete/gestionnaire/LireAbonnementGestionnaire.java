package ca.vinaitsolution.vinafoodservice.locataire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.LicencesActives;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesLocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.OffreLecture;
import ca.vinaitsolution.vinafoodservice.locataire.application.requete.LireAbonnementRequete;
import ca.vinaitsolution.vinafoodservice.locataire.application.vue.AbonnementVue;

import java.util.Optional;

/** Offre souscrite et licences actives d'un tenant (MT-10 b, CA-5) ; absent si le tenant n'est pas inscrit. */
public class LireAbonnementGestionnaire {

    private final ModulesLocataireLecture registre;
    private final OffreLecture offres;
    private final LicencesActives licences;

    public LireAbonnementGestionnaire(ModulesLocataireLecture registre, OffreLecture offres, LicencesActives licences) {
        this.registre = registre;
        this.offres = offres;
        this.licences = licences;
    }

    public Optional<AbonnementVue> traiter(LireAbonnementRequete requete) {
        return registre.inactifs(requete.locataire())
                .map(inscrit -> new AbonnementVue(offres.souscrite(requete.locataire()), licences.actives(requete.locataire())));
    }
}
