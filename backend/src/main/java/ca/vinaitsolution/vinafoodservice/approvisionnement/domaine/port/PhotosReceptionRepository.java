package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Photos de non-conformité (VF-91), en ajout seul ; la liste des photos d'une réception se lit avec elle ({@code ReceptionLecture}). */
public interface PhotosReceptionRepository {

    /** Nombre de photos déjà jointes à un article d'une réception. */
    int nombre(LocataireId locataire, ReceptionId reception, DenreeId denree);

    void ajouter(PhotoNonConformite photo);

    /** La photo, si elle est jointe à une réception de cette commande du tenant ; vide sinon. */
    Optional<PhotoNonConformite> deLaCommande(LocataireId locataire, CommandeId commande, PhotoId photo);
}
