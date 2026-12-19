package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.finance.application.commande.JoindrePieceCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PiecesJointesDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DemandeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NomPieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PieceJointeId;

import java.util.UUID;

/**
 * Joint une pièce à une demande de la portée de saisie (VF-41, EF-43 ; ADR 0169) : nom, taille, format et contenu admis par le
 * domaine, binaire déposé puis pièce inscrite — un binaire orphelin, si l'inscription échoue, n'est jamais servi (il n'est lu qu'au
 * travers d'une pièce inscrite).
 */
public class JoindrePieceGestionnaire {

    private final PiecesJointesDemandes contexte;

    public JoindrePieceGestionnaire(PiecesJointesDemandes contexte) {
        this.contexte = contexte;
    }

    public UUID traiter(JoindrePieceCommande commande) {
        NomPieceJointe nom = NomPieceJointe.saisi(commande.nom());
        DemandeVue demande = contexte.demande(commande.locataire(), commande.demande(), PermissionControlePrix.SAISIR);
        DemandeId id = new DemandeId(demande.id());
        PieceJointe piece = new PieceJointe.Demande(commande.locataire(), id, demande.etat(), contexte.pieces().nombre(commande.locataire(), id))
                .joindre(new PieceJointeId(contexte.services().identifiants().nouveau()), nom, commande.octets(),
                        new PieceJointe.Depot(commande.auteur(), contexte.services().horloge().maintenant()));
        contexte.stockage().deposer(piece, commande.octets());
        contexte.pieces().ajouter(piece);
        return piece.id().valeur();
    }
}
