package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FormatPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoAdmise;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/**
 * Photo d'une non-conformité constatée au quai (VF-91, EF-39 ; ADR 0203) : jointe à un article d'une réception en cours dont le dernier
 * constat est non conforme ; format, taille et empreinte SHA-256 du binaire déposé (nettoyé de ses métadonnées), qui l'a déposée et
 * quand. En ajout seul : une photo ne change plus.
 */
public record PhotoNonConformite(PhotoId id, LocataireId locataire, ReceptionId reception, DenreeId denree, Fichier fichier,
                                 Acte depot) {

    /** Photo déposée, avant d'être jointe : identifiant, binaire admis, qui la dépose et quand. */
    public record Deposee(PhotoId id, PhotoAdmise admise, Acte par) {

        public Deposee {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(admise, "admise");
            Objects.requireNonNull(par, "par");
        }
    }

    /** Format, taille en octets et empreinte du binaire déposé. */
    public record Fichier(FormatPhoto format, int taille, String empreinte) {

        public Fichier {
            Objects.requireNonNull(format, "format");
            Objects.requireNonNull(empreinte, "empreinte");
            if (taille <= 0) {
                throw new IllegalArgumentException("Photo vide");
            }
        }
    }

    public PhotoNonConformite {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(reception, "reception");
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(fichier, "fichier");
        Objects.requireNonNull(depot, "depot");
    }
}
