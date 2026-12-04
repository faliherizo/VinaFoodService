package ca.vinaitsolution.vinafoodservice.tarification.domaine.service;

import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.LignePrix;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleRetenu;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ErreurLigne;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.LigneSaisie;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SeuilVariation;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Contrôle des lignes d'une liste de prix (VF-03, CA-2 et CA-5) : chaque ligne lisible doit désigner un article actif du
 * fournisseur, une seule fois, avec un prix valide ; reconnue, elle est comparée au prix en vigueur à la date de la liste et mise en
 * quarantaine si la variation dépasse le seuil du tenant.
 */
public final class ControleListePrix {

    public static final String COLONNE_CODE = "code_produit";
    public static final String COLONNE_PRIX = "prix";
    static final String ARTICLE_INCONNU = "tarification.ligne.article-inconnu";
    static final String DOUBLON = "tarification.ligne.doublon";
    static final String PRIX_INVALIDE = "tarification.ligne.prix-invalide";

    private final Map<String, ArticleRetenu> articles;
    private final Map<ArticleId, Montant> enVigueur;
    private final SeuilVariation seuil;

    /** Articles actifs du fournisseur par code produit, prix en vigueur par article à la date de la liste, seuil du tenant. */
    public ControleListePrix(Map<String, ArticleRetenu> articles, Map<ArticleId, Montant> enVigueur, SeuilVariation seuil) {
        this.articles = Map.copyOf(articles);
        this.enVigueur = Map.copyOf(enVigueur);
        this.seuil = seuil;
    }

    public List<LignePrix> controler(List<LigneSaisie> lignes) {
        Set<String> vus = new HashSet<>();
        return lignes.stream().map(ligne -> controler(ligne, vus)).toList();
    }

    private LignePrix controler(LigneSaisie ligne, Set<String> vus) {
        LignePrix.Saisie saisie = new LignePrix.Saisie(ligne.codeProduit(), ligne.prix());
        if (ligne.erreurLecture().isPresent()) {
            return LignePrix.erronee(ligne.numero(), saisie, List.of(ligne.erreurLecture().get()));
        }
        List<ErreurLigne> erreurs = new ArrayList<>();
        Optional<ArticleRetenu> article = Optional.ofNullable(articles.get(ligne.codeProduit()));
        if (!vus.add(ligne.codeProduit())) {
            erreurs.add(new ErreurLigne(Optional.of(COLONNE_CODE), DOUBLON));
        } else if (article.isEmpty()) {
            erreurs.add(new ErreurLigne(Optional.of(COLONNE_CODE), ARTICLE_INCONNU));
        }
        Optional<Montant> prix = Montant.lire(ligne.prix());
        if (prix.isEmpty()) {
            erreurs.add(new ErreurLigne(Optional.of(COLONNE_PRIX), PRIX_INVALIDE));
        }
        if (!erreurs.isEmpty()) {
            return LignePrix.erronee(ligne.numero(), saisie, erreurs);
        }
        return LignePrix.controlee(ligne.numero(), saisie, new LignePrix.Controle(article.get(), prix.get(),
                Optional.ofNullable(enVigueur.get(article.get().article())), Optional.empty()), seuil);
    }
}
