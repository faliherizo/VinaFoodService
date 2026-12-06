package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;

/**
 * Nature d'un mouvement d'inventaire : invariant du domaine, car le solde en dépend (MCD, référentiels dynamiques §5). Elle impose le
 * signe de la quantité : une entrée ajoute, une sortie ou une perte retire, un transfert ou un ajustement fait l'un ou l'autre.
 */
public enum NatureMouvement {
    ENTREE(Sens.POSITIF),
    SORTIE_PRODUCTION(Sens.NEGATIF),
    SORTIE_TRAITEUR(Sens.NEGATIF),
    PERTE(Sens.NEGATIF),
    TRANSFERT(Sens.NON_NUL),
    AJUSTEMENT(Sens.NON_NUL);

    private enum Sens { POSITIF, NEGATIF, NON_NUL }

    private final Sens sens;

    NatureMouvement(Sens sens) {
        this.sens = sens;
    }

    /** La quantité signée a-t-elle le signe que la nature impose ? */
    public boolean admet(BigDecimal quantite) {
        return switch (sens) {
            case POSITIF -> quantite.signum() > 0;
            case NEGATIF -> quantite.signum() < 0;
            case NON_NUL -> quantite.signum() != 0;
        };
    }

    /** Un mouvement qui fait entrer de la marchandise acquise porte son propre coût : l'entrée et le transfert entrant. */
    public boolean porteUnCoutEntrant(BigDecimal quantite) {
        return this == ENTREE || this == TRANSFERT && quantite.signum() > 0;
    }

    /** Famille au bilan (EF-35) : un transfert entrant est une entrée, un transfert sortant une utilisation. */
    public FamilleMouvement famille(BigDecimal quantite) {
        if (this == AJUSTEMENT) {
            return FamilleMouvement.CORRECTION;
        }
        return porteUnCoutEntrant(quantite) ? FamilleMouvement.ENTREE : FamilleMouvement.UTILISATION;
    }
}
