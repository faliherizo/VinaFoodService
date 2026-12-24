package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.AjouterPhotoConstatCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesReceptions;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.PhotosReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ContenuPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoAdmise;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;

import java.util.UUID;

/**
 * Joint la photo d'une non-conformité à un article de la réception en cours (VF-91, EF-39 ; ADR 0203) : photo admise et nettoyée de
 * ses métadonnées par le domaine, réception dans la portée de {@code approvisionnement.recevoir}, article constaté non conforme et sous
 * le plafond ; binaire déposé puis photo inscrite — un binaire orphelin, si l'inscription échoue, n'est jamais servi (il n'est lu qu'au
 * travers d'une photo inscrite).
 */
public class AjouterPhotoConstatGestionnaire {

    private final AccesReceptions acces;
    private final Photos photos;
    private final Services services;

    /** Photos inscrites et leur stockage. */
    public record Photos(PhotosReceptionRepository inscrites, StockagePhotosReception stockage) {
    }

    /** Horloge et identifiants. */
    public record Services(Horloge horloge, GenerateurIdentifiant identifiants) {
    }

    public AjouterPhotoConstatGestionnaire(AccesReceptions acces, Photos photos, Services services) {
        this.acces = acces;
        this.photos = photos;
        this.services = services;
    }

    public UUID traiter(AjouterPhotoConstatCommande commande) {
        PhotoAdmise admise = ContenuPhoto.admettre(commande.octets());
        Reception reception = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.RECEVOIR);
        int deja = photos.inscrites().nombre(commande.locataire(), reception.id(), commande.denree());
        PhotoNonConformite photo = reception.photographier(commande.denree(), new PhotoNonConformite.Deposee(
                new PhotoId(services.identifiants().nouveau()), admise, new Acte(commande.auteur(), services.horloge().maintenant())), deja);
        photos.stockage().deposer(photo, admise.octets());
        photos.inscrites().ajouter(photo);
        return photo.id().valeur();
    }
}
