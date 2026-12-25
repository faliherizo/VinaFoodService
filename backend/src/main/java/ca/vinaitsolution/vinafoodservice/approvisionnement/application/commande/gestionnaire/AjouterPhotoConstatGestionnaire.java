package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.AjouterPhotoConstatCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesReceptions;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.PhotosReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service.AdmissionPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoAdmise;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;

import java.util.UUID;

/**
 * Joint la photo d'une non-conformité à un article de la réception en cours (VF-91, EF-39 ; ADR 0203) : réception dans la portée de
 * {@code approvisionnement.recevoir} (avant toute lecture des octets), photo admise et nettoyée de ses métadonnées par le domaine,
 * article constaté non conforme et sous le plafond ; binaire déposé puis photo inscrite — si l'inscription échoue (plafond atteint
 * ou réception attestée entre-temps), le binaire est retiré.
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
        Reception reception = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.RECEVOIR);
        PhotoAdmise admise = AdmissionPhoto.admettre(commande.octets());
        int deja = photos.inscrites().nombre(commande.locataire(), reception.id(), commande.denree());
        PhotoNonConformite photo = reception.photographier(commande.denree(), new PhotoNonConformite.Deposee(
                new PhotoId(services.identifiants().nouveau()), admise, new Acte(commande.auteur(), services.horloge().maintenant())), deja);
        BinairePhotoVue binaire = BinairePhotoVue.de(photo);
        photos.stockage().deposer(binaire, admise.octets());
        try {
            photos.inscrites().ajouter(photo);
        } catch (RuntimeException refus) {
            photos.stockage().retirer(binaire);
            throw refus;
        }
        return photo.id().valeur();
    }
}
