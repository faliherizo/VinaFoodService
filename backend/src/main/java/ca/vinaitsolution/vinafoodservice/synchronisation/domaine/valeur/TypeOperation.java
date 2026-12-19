package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur;

/**
 * Saisies que la tablette rejoue : constat d'un article reçu (VF-10), compte d'une denrée à une prise (VF-11) (VF-15) ; portions d'un
 * mets à un repas et surplus (VF-13), mise au congélateur d'un surplus et sa sortie, inscription d'un lot reçu (VF-12) (VF-40).
 */
public enum TypeOperation {
    CONSTAT_RECEPTION,
    COMPTE_INVENTAIRE,
    PRODUCTION_REPAS,
    SURPLUS_REPAS,
    CONGELATION_SURPLUS,
    SORTIE_CONGELATION,
    INSCRIPTION_LOT
}
