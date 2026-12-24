package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.PhotosReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.depot.PhotoConstatDepot;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.persistance.mappeur.ReceptionPersistanceMappeur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Photos de non-conformité en JPA dans la portée du tenant (VF-91, ADR 0009, 0203), en ajout seul ; le déclencheur refuse une photo
 * d'une réception attestée (défense en profondeur).
 */
@Repository
public class PhotosReceptionRepositoryAdaptateur implements PhotosReceptionRepository {

    private final PhotoConstatDepot photos;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public PhotosReceptionRepositoryAdaptateur(PhotoConstatDepot photos, EntityManager entites, PorteeLocataire portee) {
        this.photos = photos;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public int nombre(LocataireId locataire, ReceptionId reception, DenreeId denree) {
        portee.appliquer(locataire);
        return Math.toIntExact(photos.countByLocataireIdAndReceptionIdAndDenreeId(locataire.valeur(), reception.valeur(), denree.valeur()));
    }

    @Override
    @Transactional
    public void ajouter(PhotoNonConformite photo) {
        portee.appliquer(photo.locataire());
        entites.persist(ReceptionPersistanceMappeur.entite(photo));
        entites.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PhotoNonConformite> deLaCommande(LocataireId locataire, CommandeId commande, PhotoId photo) {
        portee.appliquer(locataire);
        return photos.deLaCommande(locataire.valeur(), commande.valeur(), photo.valeur()).map(ReceptionPersistanceMappeur::photo);
    }
}
