package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireSecondFacteurRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatSecondFacteurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;

import java.util.Optional;

/** État du second facteur de la personne connectée : inactif tant qu'il n'est pas confirmé. */
public class LireSecondFacteurGestionnaire {

    static final EtatSecondFacteurVue INACTIF = new EtatSecondFacteurVue(false, 0);

    private final UtilisateurRepository utilisateurs;
    private final SecondFacteurRepository facteurs;

    public LireSecondFacteurGestionnaire(UtilisateurRepository utilisateurs, SecondFacteurRepository facteurs) {
        this.utilisateurs = utilisateurs;
        this.facteurs = facteurs;
    }

    public Optional<EtatSecondFacteurVue> traiter(LireSecondFacteurRequete requete) {
        return Optional.of(utilisateurs.parSujet(requete.locataire(), requete.sujet())
                .flatMap(utilisateur -> facteurs.charger(requete.locataire(), utilisateur.id()))
                .filter(facteur -> facteur.etat().estActif())
                .map(facteur -> new EtatSecondFacteurVue(true, facteurs.compterCodesSecours(facteur.locataire(), facteur.utilisateur())))
                .orElse(INACTIF));
    }
}
