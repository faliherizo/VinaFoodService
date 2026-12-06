package ca.vinaitsolution.vinafoodservice.traiteur.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.CoutPortionTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ArticlePropose;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CoutEstime;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.NatureArticle;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Coût estimé d'une proposition au site et au jour du service (ADR 0116, 0121) : coût par portion publié de chaque mets × portions.
 * Une denrée n'a pas encore de coût publié (coût de lot à venir) et un mets non chiffré rend l'estimation partielle.
 */
public record EstimationCout(CoutsTraiteur couts) {

    public EstimationCout {
        Objects.requireNonNull(couts, "couts");
    }

    public CoutEstime estimer(LocataireId locataire, SiteId site, LocalDate jour, Proposition proposition) {
        Set<UUID> recettes = proposition.articles().stream().filter(article -> article.nature() == NatureArticle.METS)
                .map(ArticlePropose::objetId).collect(Collectors.toSet());
        Map<UUID, CoutPortionTraiteurVue> parPortion = recettes.isEmpty() ? Map.of()
                : couts.coutsParPortion(locataire, site, jour, recettes);
        BigDecimal montant = BigDecimal.ZERO;
        boolean estPartiel = false;
        for (ArticlePropose article : proposition.articles()) {
            CoutPortionTraiteurVue cout = article.nature() == NatureArticle.METS ? parPortion.get(article.objetId()) : null;
            if (cout == null) {
                estPartiel = true;
                continue;
            }
            montant = montant.add(cout.coutParPortion().multiply(article.quantite()));
            estPartiel = estPartiel || cout.estPartiel();
        }
        return new CoutEstime(montant, estPartiel);
    }
}
