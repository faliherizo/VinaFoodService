package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.PhotosReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.PhotoConstatDepot;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Lecture des photos de non-conformité en JPA dans la portée du tenant (VF-91, CQRS) : la photo d'une réception de la commande. */
@Repository
public class PhotosReceptionLectureAdaptateur implements PhotosReceptionLecture {

    private final PhotoConstatDepot photos;
    private final PorteeLocataire portee;

    public PhotosReceptionLectureAdaptateur(PhotoConstatDepot photos, PorteeLocataire portee) {
        this.photos = photos;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BinairePhotoVue> deLaCommande(LocataireId locataire, CommandeId commande, PhotoId photo) {
        portee.appliquer(locataire);
        return photos.deLaCommande(locataire.valeur(), commande.valeur(), photo.valeur())
                .map(ligne -> new BinairePhotoVue(ligne.locataireId(), ligne.article().receptionId(), ligne.id(),
                        ligne.fichier().typeMedia()));
    }
}
