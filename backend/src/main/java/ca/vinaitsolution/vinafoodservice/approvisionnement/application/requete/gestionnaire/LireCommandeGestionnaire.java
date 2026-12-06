package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireCommandeRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.Annuaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.VisibiliteCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;

import java.util.Optional;

/** Une commande visible de l'utilisateur et ses lignes ; vide sinon (404). */
public class LireCommandeGestionnaire {

    private final CommandeLecture lecture;
    private final VisibiliteCommandes visibilite;
    private final Annuaire annuaire;

    public LireCommandeGestionnaire(CommandeLecture lecture, VisibiliteCommandes visibilite, Annuaire annuaire) {
        this.lecture = lecture;
        this.visibilite = visibilite;
        this.annuaire = annuaire;
    }

    public Optional<CommandeDetailVue> traiter(LireCommandeRequete requete) {
        return lecture.commande(requete.locataire(), requete.commande()).filter(visibilite::voit)
                .map(commande -> annuaire.nommer(requete.locataire(), commande));
    }
}
