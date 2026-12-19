package ca.vinaitsolution.vinafoodservice.finance.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.PieceJointe;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PieceJointeId;

import java.util.List;
import java.util.Optional;

/** Pièces jointes des demandes (VF-41), en ajout seul, dans la portée du tenant. */
public interface PiecesJointesRepository {

    void ajouter(PieceJointe piece);

    long nombre(LocataireId locataire, DemandeId demande);

    /** Pièces de la demande, de la plus ancienne à la plus récente. */
    List<PieceJointe> lister(LocataireId locataire, DemandeId demande);

    Optional<PieceJointe> charger(LocataireId locataire, DemandeId demande, PieceJointeId piece);
}
