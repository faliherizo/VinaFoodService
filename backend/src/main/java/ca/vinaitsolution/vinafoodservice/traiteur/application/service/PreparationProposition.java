package ca.vinaitsolution.vinafoodservice.traiteur.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ArticleSaisiCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.DenreesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.MetsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.DenreeTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.MetsTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ArticlePropose;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.NatureArticle;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Proposition;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Valide la proposition saisie par le chef : de 1 à 30 articles, chacun un mets actif du bottin (en portions) ou une denrée active
 * du catalogue (dans son unité principale), en quantité de 0 exclu à 100 000. Les erreurs sont nommées par article.
 */
public record PreparationProposition(MetsTraiteur mets, DenreesTraiteur denrees) {

    static final String REQUISE = "traiteur.decision.proposition-requise";
    static final String OBJET_INCONNU = "traiteur.proposition.objet-inconnu";
    static final String QUANTITE_INVALIDE = "traiteur.proposition.quantite-invalide";

    public PreparationProposition {
        Objects.requireNonNull(mets, "mets");
        Objects.requireNonNull(denrees, "denrees");
    }

    /** La proposition, si la saisie est valide ; les erreurs sont ajoutées à {@code erreurs}. */
    public Optional<Proposition> lire(LocataireId locataire, List<ArticleSaisiCommande> saisis, ErreursValidation erreurs) {
        if (saisis.isEmpty() || saisis.size() > Proposition.ARTICLES_MAX) {
            erreurs.ajouter("proposition", REQUISE);
            return Optional.empty();
        }
        Catalogues catalogues = new Catalogues(mets.parIdentifiants(locataire, objets(saisis, NatureArticle.METS.name())),
                denrees.parIdentifiants(locataire, objets(saisis, NatureArticle.DENREE.name())));
        List<ArticlePropose> articles = new ArrayList<>();
        for (int rang = 0; rang < saisis.size(); rang++) {
            article(saisis.get(rang), "proposition[" + rang + "].", catalogues, erreurs).ifPresent(articles::add);
        }
        return articles.size() == saisis.size() ? Optional.of(new Proposition(articles)) : Optional.empty();
    }

    /** Mets et denrées connus des articles saisis. */
    private record Catalogues(Map<UUID, MetsTraiteurVue> mets, Map<UUID, DenreeTraiteurVue> denrees) {
    }

    private static Set<UUID> objets(List<ArticleSaisiCommande> saisis, String nature) {
        return saisis.stream().filter(saisi -> nature.equals(saisi.nature()) && saisi.objetId() != null)
                .map(ArticleSaisiCommande::objetId).collect(Collectors.toSet());
    }

    private static Optional<ArticlePropose> article(ArticleSaisiCommande saisi, String prefixe, Catalogues catalogues,
                                                    ErreursValidation erreurs) {
        Optional<NatureArticle> nature = erreurs.champ(() -> NatureArticle.lire(saisi.nature(), prefixe + "nature"));
        boolean quantiteAdmise = ArticlePropose.estQuantiteAdmise(saisi.quantite());
        if (!quantiteAdmise) {
            erreurs.ajouter(prefixe + "quantite", QUANTITE_INVALIDE);
        }
        // Une quantité invalide n'empêche pas de vérifier l'objet : toutes les erreurs de l'article sont rendues ensemble.
        BigDecimal quantite = quantiteAdmise ? saisi.quantite() : BigDecimal.ONE;
        Optional<ArticlePropose> article = nature.flatMap(lue -> connu(lue, saisi.objetId(), quantite, catalogues));
        if (nature.isPresent() && article.isEmpty()) {
            erreurs.ajouter(prefixe + "objetId", OBJET_INCONNU);
        }
        return quantiteAdmise ? article : Optional.empty();
    }

    private static Optional<ArticlePropose> connu(NatureArticle nature, UUID objet, BigDecimal quantite, Catalogues catalogues) {
        if (objet == null) {
            return Optional.empty();
        }
        if (nature == NatureArticle.METS) {
            return Optional.ofNullable(catalogues.mets().get(objet)).map(mets -> new ArticlePropose(nature, mets.id(), mets.nom(),
                    quantite, Optional.empty()));
        }
        return Optional.ofNullable(catalogues.denrees().get(objet)).filter(DenreeTraiteurVue::estActive)
                .map(denree -> new ArticlePropose(nature, denree.id(), denree.nom(), quantite, Optional.of(denree.unitePrincipaleId())));
    }
}
