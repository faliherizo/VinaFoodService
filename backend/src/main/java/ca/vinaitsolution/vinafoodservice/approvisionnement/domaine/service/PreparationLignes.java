package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.politique.PolitiqueOffreRetenue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Lignes d'une commande à un fournisseur (EF-36) : chaque besoin net positif pour lequel le fournisseur a une offre, commandé dans
 * l'article que la politique retient ; la quantité proposée est le besoin net ÷ facteur de l'article, arrondi à l'unité de commande
 * supérieure (« 6 caisses (60 kg) » pour 55,5 kg), plafonnée à la quantité maximale d'une ligne.
 */
public class PreparationLignes {

    private static final BigDecimal PLAFOND = BigDecimal.valueOf(QuantiteCommandee.MAXIMUM);

    private final PolitiqueOffreRetenue politique;

    public PreparationLignes(PolitiqueOffreRetenue politique) {
        this.politique = Objects.requireNonNull(politique, "politique");
    }

    public List<LigneCommandeFournisseur> lignes(List<Besoin> besoins, Map<DenreeId, List<OffreFournisseur>> offres) {
        return besoins.stream().filter(besoin -> besoin.net().signum() > 0)
                .flatMap(besoin -> ligne(besoin, offres.getOrDefault(besoin.denree(), List.of())).stream()).toList();
    }

    private Optional<LigneCommandeFournisseur> ligne(Besoin besoin, List<OffreFournisseur> offres) {
        return politique.retenir(offres).map(offre -> {
            BigDecimal proposee = besoin.net().divide(offre.conditionnement().facteur(), 0, RoundingMode.CEILING).min(PLAFOND);
            return new LigneCommandeFournisseur(new LigneCommandeFournisseur.Article(besoin.denree(), besoin.nom(), besoin.unite(), offre.article(),
                    offre.conditionnement()), besoin.quantites(), proposee, new QuantiteCommandee(proposee), offre.prix());
        });
    }
}
