package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Avis de livraison tel que le fournisseur l'annonce (EF-41) : son numéro, le numéro de la commande, la date de livraison prévue
 * (facultative) et 1 à {@value #LIGNES_MAXIMUM} lignes, un article au plus une fois.
 */
public record ContenuAvis(NumeroAvis numero, String numeroCommande, Optional<LocalDate> livraisonPrevue, List<LigneAvis> lignes) {

    public static final int LIGNES_MAXIMUM = 500;
    public static final String COMMANDE_INVALIDE = "integration.echanges.avis-commande-invalide";
    public static final String LIGNES_INVALIDES = "integration.echanges.avis-lignes-invalides";
    public static final String ARTICLE_REPETE = "integration.echanges.avis-article-repete";

    public ContenuAvis {
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(livraisonPrevue, "livraisonPrevue");
        if (numeroCommande == null || !numeroCommande.matches("C-\\d{4}-\\d{4,6}")) {
            throw ValidationEchouee.surLeChamp("numeroCommande", COMMANDE_INVALIDE);
        }
        if (lignes == null || lignes.isEmpty() || lignes.size() > LIGNES_MAXIMUM) {
            throw ValidationEchouee.surLeChamp("lignes", LIGNES_INVALIDES);
        }
        Set<CodeProduit> vus = new HashSet<>();
        if (!lignes.stream().allMatch(ligne -> vus.add(ligne.code()))) {
            throw ValidationEchouee.surLeChamp("lignes", ARTICLE_REPETE);
        }
        lignes = List.copyOf(lignes);
    }
}
