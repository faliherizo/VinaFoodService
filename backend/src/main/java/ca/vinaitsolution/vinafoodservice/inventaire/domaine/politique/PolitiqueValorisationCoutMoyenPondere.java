package ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Valorisation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;

/**
 * Coût moyen pondéré perpétuel (ADR 0124) : une entrée vaut son coût d'achat ; tout autre mouvement vaut le coût moyen de la
 * position. Un mouvement qui ramène la quantité à zéro emporte toute la valeur restante, pour qu'aucun reste d'arrondi ne survive.
 */
public class PolitiqueValorisationCoutMoyenPondere implements PolitiqueValorisation {

    public static final String COUT_REQUIS = "inventaire.cout.requis";
    public static final String COUT_INVALIDE = "inventaire.cout.invalide";
    /** Coût unitaire maximal d'une entrée, par unité principale. */
    public static final BigDecimal COUT_MAXIMAL = new BigDecimal("1000000");
    static final int DECIMALES_VALEUR = 4;

    @Override
    public Valorisation valoriser(DemandeMouvement demande, Position position) {
        BigDecimal cout = cout(demande, position);
        BigDecimal quantite = demande.quantite();
        boolean videLaPosition = !demande.nature().porteUnCoutEntrant(quantite) && position.quantite().add(quantite).signum() == 0;
        BigDecimal valeur = videLaPosition ? position.valeur().negate()
                : quantite.multiply(cout).setScale(DECIMALES_VALEUR, RoundingMode.HALF_UP);
        return new Valorisation(cout, valeur);
    }

    private static BigDecimal cout(DemandeMouvement demande, Position position) {
        Optional<BigDecimal> entrant = demande.coutEntrant();
        if (entrant.isPresent() && (entrant.get().signum() < 0 || entrant.get().compareTo(COUT_MAXIMAL) > 0)) {
            throw ValidationEchouee.surLeChamp("coutUnitaire", COUT_INVALIDE);
        }
        if (!demande.nature().porteUnCoutEntrant(demande.quantite())) {
            return position.coutMoyen();
        }
        if (demande.nature() == NatureMouvement.ENTREE) {
            return entrant.orElseThrow(() -> ValidationEchouee.surLeChamp("coutUnitaire", COUT_REQUIS));
        }
        return entrant.orElseGet(position::coutMoyen);
    }
}
