package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Entrée du journal des échanges (VF-28) : un résumé, jamais le contenu. Fournisseur, nature, issue, instant, durée, volume (lignes de
 * prix, lignes du bon, lignes de l'avis), code stable de l'échec et référence métier (numéro de commande ou d'avis). Ni secret, ni
 * en-tête, ni donnée personnelle.
 */
public record Echange(LocataireId locataire, FournisseurId fournisseur, Nature nature, Resume resume) {

    /** Type, issue, instant et durée de l'échange. */
    public record Nature(TypeEchange type, ResultatEchange resultat, Instant le, Duration duree) {

        public Nature {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(resultat, "resultat");
            Objects.requireNonNull(le, "le");
            Objects.requireNonNull(duree, "duree");
        }
    }

    /**
     * Volume, lignes mises en quarantaine (listes de prix), code stable (échec, ou avertissement d'un succès) et référence métier (au
     * plus {@value #REFERENCE_MAXIMUM} caractères).
     */
    public record Resume(int volume, int quarantaine, Optional<String> code, Optional<String> reference) {

        public static final int REFERENCE_MAXIMUM = 40;

        public Resume {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(reference, "reference");
            if (volume < 0 || quarantaine < 0 || reference.filter(texte -> texte.length() > REFERENCE_MAXIMUM).isPresent()) {
                throw new IllegalArgumentException("Résumé d'échange hors bornes");
            }
        }
    }

    public Echange {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(resume, "resume");
    }
}
