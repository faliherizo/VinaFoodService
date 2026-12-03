package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirParametresSessionCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DureeAbsolueSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DelaiInactivite;

import java.util.Optional;

/** Définit le délai d'inactivité du tenant (B.8.3, ST-25) et sa durée absolue de session (VM-02b) ; effet à la prochaine lecture. */
public class DefinirParametresSessionGestionnaire {

    private final ParametresSessionRepository parametres;

    public DefinirParametresSessionGestionnaire(ParametresSessionRepository parametres) {
        this.parametres = parametres;
    }

    @ModificationConfiguration(domaine = "identite.session.definir")
    public void traiter(DefinirParametresSessionCommande commande) {
        DelaiInactivite inactivite = DelaiInactivite.saisi(commande.inactiviteMinutes());
        parametres.enregistrer(new ParametresSession(commande.locataire(), inactivite, dureeAbsolue(commande)));
    }

    /** Durée saisie si elle est fournie ; sinon celle que le tenant avait déjà, pour qu'une saisie partielle ne l'efface pas. */
    private Optional<DureeAbsolueSession> dureeAbsolue(DefinirParametresSessionCommande commande) {
        if (commande.estDureeAbsolueFournie()) {
            return Optional.ofNullable(commande.dureeAbsolueMinutes()).map(DureeAbsolueSession::new);
        }
        return parametres.charger(commande.locataire()).flatMap(ParametresSession::dureeAbsolue);
    }
}
