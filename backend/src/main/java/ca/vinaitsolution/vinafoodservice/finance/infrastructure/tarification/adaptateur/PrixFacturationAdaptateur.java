package ca.vinaitsolution.vinafoodservice.finance.infrastructure.tarification.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.PrixFacturation;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrixReference;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourcePrixConvenu;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PrixConvenusPublies;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.TarifsPublies;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Couche anticorruption vers les ports publiés de la tarification : le prix convenu au contrat (avec sa tolérance) pour les articles
 * qui en ont un, sinon le prix de la liste en vigueur au jour de la livraison ; aucun type de la tarification ne traverse.
 */
@Component
public class PrixFacturationAdaptateur implements PrixFacturation {

    private final PrixConvenusPublies convenus;
    private final TarifsPublies tarifs;

    public PrixFacturationAdaptateur(PrixConvenusPublies convenus, TarifsPublies tarifs) {
        this.convenus = convenus;
        this.tarifs = tarifs;
    }

    @Override
    public Map<UUID, PrixReference> prix(LocataireId locataire, Achat achat, Set<UUID> articles) {
        Map<UUID, PrixReference> prix = new HashMap<>();
        convenus.prixConvenus(locataire, new PrixConvenusPublies.Achat(achat.fournisseur().valeur(), achat.site().valeur(), achat.jour()),
                articles).forEach((article, convenu) -> prix.put(article, new PrixReference(convenu.prix(), SourcePrixConvenu.CONTRAT,
                Optional.of(convenu.tolerance()), Optional.of(convenu.numeroContrat()))));
        Set<UUID> sansContrat = articles.stream().filter(article -> !prix.containsKey(article)).collect(Collectors.toSet());
        if (!sansContrat.isEmpty()) {
            Map<UUID, BigDecimal> listes = tarifs.prixEnVigueur(locataire, sansContrat, achat.jour());
            listes.forEach((article, montant) -> prix.put(article, new PrixReference(montant, SourcePrixConvenu.LISTE_PRIX, Optional.empty())));
        }
        return Map.copyOf(prix);
    }
}
