package ca.vinaitsolution.vinafoodservice.commun.application.pagination;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Page demandée (à partir de 1, au plus {@value #PAGE_MAXIMALE}) et taille bornée : aucune lecture de collection n'est illimitée (normes
 * §5). La borne de la page garde le décalage dans un entier (écart E-07 : une page démesurée finissait en erreur 500).
 */
public record Pagination(int page, int taille) {

    public static final int TAILLE_MAXIMALE = 100;
    public static final int TAILLE_PAR_DEFAUT = 20;
    public static final int PAGE_MAXIMALE = 100_000;
    static final String PAGE_INVALIDE = "commun.pagination.page-invalide";
    static final String TAILLE_INVALIDE = "commun.pagination.taille-invalide";

    public Pagination {
        if (page < 1 || page > PAGE_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("page", PAGE_INVALIDE);
        }
        if (taille < 1 || taille > TAILLE_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("taille", TAILLE_INVALIDE);
        }
    }

    public int decalage() {
        return (page - 1) * taille;
    }
}
