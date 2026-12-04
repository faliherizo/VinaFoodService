package ca.vinaitsolution.vinafoodservice.tarification.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ArticlesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixEnVigueur;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.TarificationFabrique;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Articles actifs du fournisseur {@link ReferencesTarificationFixes#DISTRIBUTION_NORD} (« DN-1 » à « DN-3 ») et leurs prix en vigueur ;
 * retient les codes, les articles et le jour demandés.
 */
final class CatalogueTarificationFixe implements ArticlesTarification, PrixEnVigueur {

    static final FournisseurId FOURNISSEUR = new FournisseurId(ReferencesTarificationFixes.DISTRIBUTION_NORD.id());
    static final ArticleRetenu DN_1 = TarificationFabrique.article("DN-1");
    static final ArticleRetenu DN_2 = TarificationFabrique.article("DN-2");
    static final ArticleRetenu DN_3 = TarificationFabrique.article("DN-3");

    private final Map<ArticleId, Montant> enVigueur = new HashMap<>();
    private Set<String> codesDemandes = Set.of();
    private Set<ArticleId> articlesDemandes = Set.of();
    private LocalDate jourDemande;

    void enVigueur(ArticleRetenu article, String prix) {
        enVigueur.put(article.article(), TarificationFabrique.montant(prix));
    }

    @Override
    public Map<String, ArticleRetenu> actifsParCode(LocataireId locataire, FournisseurId fournisseur, Set<String> codes) {
        codesDemandes = Set.copyOf(codes);
        return Set.of(DN_1, DN_2, DN_3).stream().filter(article -> fournisseur.equals(FOURNISSEUR))
                .filter(article -> codes.contains(article.codeProduit()))
                .collect(Collectors.toMap(ArticleRetenu::codeProduit, article -> article));
    }

    @Override
    public Map<ArticleId, Montant> prix(LocataireId locataire, Set<ArticleId> articles, LocalDate jour) {
        articlesDemandes = Set.copyOf(articles);
        jourDemande = jour;
        return enVigueur.entrySet().stream().filter(prix -> articles.contains(prix.getKey()))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    Set<String> codesDemandes() {
        return codesDemandes;
    }

    Set<ArticleId> articlesDemandes() {
        return articlesDemandes;
    }

    LocalDate jourDemande() {
        return jourDemande;
    }
}
