package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Objects;
import java.util.Optional;

/**
 * Ce que le résident demande (EF-57, maquette 20) : type de service, moment, nombre de personnes, lieu, restrictions alimentaires et
 * remarques. Les restrictions se comptent (« 2 sans gluten ») sans nommer personne : une allergie nominative serait un renseignement
 * de santé que la solution ne conserve pas (architecture, sécurité).
 */
public record Besoin(TypeTraiteurId type, Moment moment, int personnes, TexteBorne lieu, Optional<TexteBorne> restrictions,
                     Optional<TexteBorne> remarques) {

    public static final int PERSONNES_MAX = 500;
    public static final TexteBorne.Regle LIEU = new TexteBorne.Regle(1, 120, "lieu", "traiteur.demande.lieu-invalide");
    public static final TexteBorne.Regle RESTRICTIONS = new TexteBorne.Regle(1, 300, "restrictions",
            "traiteur.demande.restrictions-invalides");
    public static final TexteBorne.Regle REMARQUES = new TexteBorne.Regle(1, 500, "remarques", "traiteur.demande.remarques-invalides");
    static final String PERSONNES_INVALIDES = "traiteur.demande.personnes-invalides";

    public Besoin {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(moment, "moment");
        Objects.requireNonNull(lieu, "lieu");
        Objects.requireNonNull(restrictions, "restrictions");
        Objects.requireNonNull(remarques, "remarques");
        if (personnes < 1 || personnes > PERSONNES_MAX) {
            throw new IllegalArgumentException("Nombre de personnes hors bornes");
        }
    }

    /** @throws ValidationEchouee sur « personnes » si le nombre est absent ou hors de 1 à {@value #PERSONNES_MAX} */
    public static int personnes(Integer saisie) {
        if (saisie == null || saisie < 1 || saisie > PERSONNES_MAX) {
            throw ValidationEchouee.surLeChamp("personnes", PERSONNES_INVALIDES);
        }
        return saisie;
    }
}
