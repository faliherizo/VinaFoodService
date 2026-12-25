package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/**
 * Binaire des photos de non-conformité (VF-91, ADR 0203) : fichiers sur le poste et en essai, stockage objet en exploitation ; le choix
 * est une donnée de configuration. Chaque binaire est désigné par le tenant, la réception et la photo, jamais par un nom reçu.
 */
public interface StockagePhotosReception {

    void deposer(BinairePhotoVue photo, byte[] octets);

    /** Octets de la photo ; vide si aucun binaire n'est déposé sous son nom. */
    Optional<byte[]> lire(BinairePhotoVue photo);

    /** Retire le binaire d'une photo dont l'inscription a échoué (aucun binaire orphelin) ; rien s'il n'y en a pas. */
    void retirer(BinairePhotoVue photo);

    /** Retire tous les binaires du tenant (destruction du tenant, ADR 0017). */
    void retirerTout(LocataireId locataire);
}
