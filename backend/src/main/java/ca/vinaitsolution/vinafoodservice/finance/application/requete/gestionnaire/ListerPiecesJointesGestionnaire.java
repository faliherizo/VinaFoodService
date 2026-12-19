package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerPiecesJointesRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PiecesJointesDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PieceJointeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;

import java.util.List;

/** Pièces jointes d'une demande de la portée de lecture (VF-41), au plus cinq : la liste n'a pas à être paginée. */
public class ListerPiecesJointesGestionnaire {

    private final PiecesJointesDemandes contexte;

    public ListerPiecesJointesGestionnaire(PiecesJointesDemandes contexte) {
        this.contexte = contexte;
    }

    @LectureComposeeBornee(borne = "≤ 5 pièces par demande (plafond du domaine)")
    public List<PieceJointeVue> traiter(ListerPiecesJointesRequete requete) {
        contexte.demande(requete.locataire(), requete.demande(), PermissionControlePrix.LIRE);
        return contexte.pieces().lister(requete.locataire(), new DemandeId(requete.demande())).stream()
                .map(ListerPiecesJointesGestionnaire::vue).toList();
    }

    static PieceJointeVue vue(PieceJointe piece) {
        PieceJointe.Fichier fichier = piece.fichier();
        return new PieceJointeVue(piece.id().valeur(), fichier.nom().valeur(), fichier.format().typeMedia(), fichier.taille(),
                fichier.empreinte(), piece.depot().par().sujet(), piece.depot().le());
    }
}
