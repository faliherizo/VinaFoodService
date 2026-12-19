package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.LirePieceJointeRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PiecesJointesDemandes;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.FichierPieceJointeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.PieceJointeIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionControlePrix;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PieceJointeId;

/** Binaire d'une pièce jointe d'une demande de la portée de lecture (VF-41) ; pièce ou binaire absent : 404. */
public class LirePieceJointeGestionnaire {

    private final PiecesJointesDemandes contexte;

    public LirePieceJointeGestionnaire(PiecesJointesDemandes contexte) {
        this.contexte = contexte;
    }

    @LectureComposeeBornee(borne = "une pièce de 5 Mio au plus")
    public FichierPieceJointeVue traiter(LirePieceJointeRequete requete) {
        contexte.demande(requete.locataire(), requete.demande(), PermissionControlePrix.LIRE);
        PieceJointe piece = contexte.pieces().charger(requete.locataire(), new DemandeId(requete.demande()),
                new PieceJointeId(requete.piece())).orElseThrow(PieceJointeIntrouvable::new);
        byte[] octets = contexte.stockage().lire(piece).orElseThrow(PieceJointeIntrouvable::new);
        return new FichierPieceJointeVue(piece.fichier().nom().valeur(), piece.fichier().format().typeMedia(), octets);
    }
}
