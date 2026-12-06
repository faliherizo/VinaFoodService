package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

/** Alerte écrite d'une position : stock théorique négatif (sorties au-delà du compté), ou écart hors seuil à la dernière prise. */
public enum AlerteStock {
    STOCK_NEGATIF,
    ECART_HORS_SEUIL
}
