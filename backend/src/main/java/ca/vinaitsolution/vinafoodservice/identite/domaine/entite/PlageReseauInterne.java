package ca.vinaitsolution.vinafoodservice.identite.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PlageReseauId;

import java.util.Objects;

/** Plage d'adresses du réseau de l'établissement (EF-33) : une connexion qui en vient n'exige pas de second facteur. */
public record PlageReseauInterne(PlageReseauId id, LocataireId locataire, PlageReseau plage, String libelle) {

    public static final String CHAMP_LIBELLE = "libelle";
    public static final String LIBELLE_INVALIDE = "identite.reseau.libelle-invalide";
    public static final String PUBLIQUE = "identite.reseau.plage-publique";
    public static final String TROP_LARGE = "identite.reseau.plage-interne-trop-large";
    static final int LIBELLE_MAXIMAL = 100;
    static final int PREFIXE_MINIMAL_IPV4 = 16;
    static final int PREFIXE_MINIMAL_IPV6 = 48;

    public PlageReseauInterne {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(plage, "plage");
        libelle = libelle(libelle);
    }

    /**
     * Plage qu'un administrateur peut déclarer interne : privée (une adresse publique ne désigne pas le réseau de l'établissement et
     * dispenserait du second facteur tout un fournisseur d'accès) et au plus large /16 en IPv4, /48 en IPv6 (ADR 0045).
     *
     * @throws ValidationEchouee sur {@value PlageReseau#CHAMP} : {@value #PUBLIQUE} ou {@value #TROP_LARGE}
     */
    public static PlageReseau declarable(PlageReseau plage) {
        if (!plage.estPrivee()) {
            throw ValidationEchouee.surLeChamp(PlageReseau.CHAMP, PUBLIQUE);
        }
        int minimal = plage.estIPv4() ? PREFIXE_MINIMAL_IPV4 : PREFIXE_MINIMAL_IPV6;
        if (plage.prefixe() < minimal) {
            throw ValidationEchouee.surLeChamp(PlageReseau.CHAMP, TROP_LARGE);
        }
        return plage;
    }

    /** Libellé saisi, sans espaces aux extrémités ; 1 à {@value #LIBELLE_MAXIMAL} caractères. */
    public static String libelle(String saisi) {
        if (saisi == null || saisi.isBlank() || saisi.strip().length() > LIBELLE_MAXIMAL) {
            throw ValidationEchouee.surLeChamp(CHAMP_LIBELLE, LIBELLE_INVALIDE);
        }
        return saisi.strip();
    }
}
