package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireCommandeRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LirePhotoConstatRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ContenuPhotoVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.PhotoIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.PhotosReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;

/**
 * Contenu d'une photo de non-conformité (VF-91) : la commande doit être envoyée et visible de l'utilisateur (le fournisseur rattaché
 * voit celles de ses bons, comme les retours ; ADR 0101), la photo jointe à une de ses réceptions et son binaire présent ; sinon 404.
 */
public class LirePhotoConstatGestionnaire {

    private final LireCommandeGestionnaire commandes;
    private final PhotosReceptionRepository photos;
    private final StockagePhotosReception stockage;

    public LirePhotoConstatGestionnaire(LireCommandeGestionnaire commandes, PhotosReceptionRepository photos,
                                        StockagePhotosReception stockage) {
        this.commandes = commandes;
        this.photos = photos;
        this.stockage = stockage;
    }

    /** @throws PhotoIntrouvable si la commande est invisible ou non envoyée, la photo d'une autre commande, ou son binaire absent */
    public ContenuPhotoVue traiter(LirePhotoConstatRequete requete) {
        return commandes.traiter(new LireCommandeRequete(requete.locataire(), requete.commande()))
                .filter(commande -> EtatCommandeFournisseur.ENVOYEE.name().equals(commande.commande().bilan().etat()))
                .flatMap(commande -> photos.deLaCommande(requete.locataire(), requete.commande(), requete.photo()))
                .flatMap(photo -> stockage.lire(photo).map(octets -> new ContenuPhotoVue(photo.fichier().format().typeMedia(), octets)))
                .orElseThrow(PhotoIntrouvable::new);
    }
}
