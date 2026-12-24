package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.DecoupageParLots;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixEnVigueur;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.Montant;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.PrixDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Prix en vigueur des articles à une date, lus dans l'historique en ajout seul ({@link PrixDepot#enVigueur}) par lots de
 * {@value DecoupageParLots#TAILLE} articles (VF-87) : un article n'est que dans un lot, les prix des lots se fusionnent sans collision.
 */
@Component
public class PrixEnVigueurAdaptateur implements PrixEnVigueur {

    private final PrixDepot depot;
    private final PorteeLocataire portee;

    public PrixEnVigueurAdaptateur(PrixDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<ArticleId, Montant> prix(LocataireId locataire, Set<ArticleId> articles, LocalDate jour) {
        if (articles.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return DecoupageParLots.lots(articles.stream().map(ArticleId::valeur).toList()).stream()
                .flatMap(lot -> depot.enVigueur(locataire.valeur(), lot, jour).stream())
                .collect(Collectors.toMap(prix -> new ArticleId(prix.articleId()), prix -> new Montant(prix.montant())));
    }
}
