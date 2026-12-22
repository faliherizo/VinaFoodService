package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixConvenusPublies;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.PrixConvenuPublieVue;
import ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.depot.PrixConvenuDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Prix convenus publiés : une requête HQL, sous la portée du tenant, qui retient pour chaque article le contrat du fournisseur
 * desservant le site au jour dont le début est le plus récent (puis le numéro) ({@link PrixConvenuDepot#publies}).
 */
@Component
public class PrixConvenusPubliesAdaptateur implements PrixConvenusPublies {

    private final PrixConvenuDepot depot;
    private final PorteeLocataire portee;

    public PrixConvenusPubliesAdaptateur(PrixConvenuDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<UUID, PrixConvenuPublieVue> prixConvenus(LocataireId locataire, Achat achat, Set<UUID> articles) {
        if (articles.size() > ARTICLES_MAX) {
            throw new IllegalArgumentException("au plus " + ARTICLES_MAX + " articles par lecture des prix convenus");
        }
        if (articles.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return depot.publies(locataire.valeur(), achat, List.copyOf(articles)).stream()
                .collect(Collectors.toMap(PrixConvenuPublieVue::article, Function.identity()));
    }
}
