package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;

import java.util.Optional;

/**
 * Binaire des photographies de recette (ADR 0117) : fichiers sur le poste et en essai, stockage objet en exploitation ; le choix
 * est une donnée de configuration. Chaque binaire est désigné par le tenant, la recette et la photographie, jamais par un nom
 * reçu de l'extérieur.
 */
public interface StockagePhotos {

    /** Dépose (ou remplace) le binaire réencodé de la photographie. */
    void deposer(LocataireId locataire, ReferencePhoto photo, ImageNormalisee image);

    /** Octets de la photographie ; vide si aucun binaire n'est déposé sous ce nom. */
    Optional<byte[]> lire(LocataireId locataire, ReferencePhoto photo);

    /** Retire le binaire ; sans effet s'il n'existe pas. */
    void retirer(LocataireId locataire, ReferencePhoto photo);

    /** Retire tous les binaires du tenant (destruction du tenant, ADR 0017) ; sans effet s'il n'en a aucun. */
    void retirerTout(LocataireId locataire);
}
