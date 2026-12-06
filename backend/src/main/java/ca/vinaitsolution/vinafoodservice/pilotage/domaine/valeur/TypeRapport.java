package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

/**
 * Rapports de coûts (EF-13 à EF-16) : coût des portions servies (coût de revient à la date de référence de la période, ADR 0128) ou
 * valeur des pertes (figée à l'écriture, ADR 0125). Seul le coût servi s'attribue aux prix, aux ingrédients et aux recettes.
 */
public enum TypeRapport {
    SERVI,
    PERTES;

    public boolean estAttribuable() {
        return this == SERVI;
    }
}
