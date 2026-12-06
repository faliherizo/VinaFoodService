package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.ListerCommandesRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.Annuaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.VisibiliteCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

/** Commandes visibles de l'utilisateur, paginées, avec les noms du site et du fournisseur (VF-09). */
public class ListerCommandesGestionnaire {

    private final CommandeLecture lecture;
    private final VisibiliteCommandes visibilite;
    private final Annuaire annuaire;

    public ListerCommandesGestionnaire(CommandeLecture lecture, VisibiliteCommandes visibilite, Annuaire annuaire) {
        this.lecture = lecture;
        this.visibilite = visibilite;
        this.annuaire = annuaire;
    }

    public Page<CommandeVue> traiter(ListerCommandesRequete requete) {
        Annuaire.Memoire noms = annuaire.memoire(requete.locataire());
        return lecture.commandes(requete.locataire(), visibilite.criteres(requete.filtres()), requete.pagination()).convertir(noms::nommer);
    }
}
