package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.StockagePiecesJointes;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PiecesJointesRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.UUID;

/**
 * Dépendances communes aux pièces jointes des demandes (VF-41) et résolution d'une demande dans la portée : un fournisseur ne voit pas
 * un brouillon ; une demande hors portée ou d'un autre tenant rend 404.
 */
public record PiecesJointesDemandes(ControlePrixLecture demandes, PiecesJointesRepository pieces, StockagePiecesJointes stockage,
                                    Services services) {

    /** Portée, horloge et identifiants. */
    public record Services(PorteeControle portee, Horloge horloge, GenerateurIdentifiant identifiants) {
    }

    /** @throws DemandeIntrouvable si la demande est absente, d'un autre tenant ou hors du périmètre de la permission */
    public DemandeVue demande(LocataireId locataire, UUID demande, PermissionControlePrix permission) {
        PerimetreControle perimetre = services.portee().perimetre(permission);
        return demandes.demande(locataire, new DemandeId(demande)).map(DemandeDetailVue::demande)
                .filter(vue -> perimetre.couvre(new FournisseurId(vue.destinataire().fournisseurId()), new SiteId(vue.destinataire().siteId())))
                .filter(vue -> perimetre.nature() != PerimetreControle.Nature.FOURNISSEUR || vue.etat() != EtatAjustement.BROUILLON)
                .orElseThrow(DemandeIntrouvable::new);
    }
}
