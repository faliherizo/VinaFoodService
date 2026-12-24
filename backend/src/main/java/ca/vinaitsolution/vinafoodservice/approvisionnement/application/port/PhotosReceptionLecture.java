package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Lecture des photos de non-conformité (VF-91, CQRS) : une photo n'est rendue que jointe à une réception de la commande désignée. */
public interface PhotosReceptionLecture {

    /** La photo, si elle est jointe à une réception de cette commande du tenant ; vide sinon. */
    Optional<BinairePhotoVue> deLaCommande(LocataireId locataire, CommandeId commande, PhotoId photo);
}
