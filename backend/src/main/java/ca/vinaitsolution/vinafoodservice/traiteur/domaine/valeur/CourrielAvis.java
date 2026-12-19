package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Adresse où le résident veut être avisé de l'état de sa demande (ADR 0171) : forme simple, au plus {@value #MAXIMUM} caractères,
 * sans espace ni saut de ligne (aucune injection d'en-tête). Elle n'existe qu'avec le consentement explicite du résident et tant que
 * le tenant a activé le canal.
 */
public record CourrielAvis(String valeur) {

    public static final int MAXIMUM = 254;
    static final String CHAMP = "courrielAvis";
    static final String CHAMP_CONSENTEMENT = "consentementAvis";
    static final String INVALIDE = "traiteur.avis.courriel-invalide";
    static final String CONSENTEMENT_REQUIS = "traiteur.avis.consentement-requis";
    static final String CANAL_INACTIF = "traiteur.avis.canal-inactif";
    private static final Pattern FORME = Pattern.compile("[^\\s@<>,;:\"()\\[\\]]{1,64}@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)*\\.[A-Za-z]{2,}");

    public CourrielAvis {
        if (valeur == null || valeur.length() > MAXIMUM || !FORME.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
    }

    /**
     * Adresse donnée par le résident, vide si aucune n'est saisie ; un consentement sans adresse ne consent à rien.
     *
     * @throws ValidationEchouee si le canal est inactif, si le consentement manque ou si la forme est invalide
     */
    public static Optional<CourrielAvis> consentie(String saisie, boolean consentement, boolean canalActif) {
        String nettoyee = saisie == null ? "" : saisie.strip();
        if (nettoyee.isEmpty()) {
            return Optional.empty();
        }
        if (!canalActif) {
            throw ValidationEchouee.surLeChamp(CHAMP, CANAL_INACTIF);
        }
        if (!consentement) {
            throw ValidationEchouee.surLeChamp(CHAMP_CONSENTEMENT, CONSENTEMENT_REQUIS);
        }
        return Optional.of(new CourrielAvis(nettoyee));
    }
}
