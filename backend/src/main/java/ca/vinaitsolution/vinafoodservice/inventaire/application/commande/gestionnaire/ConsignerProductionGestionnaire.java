package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.ConsignerProductionCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CompositionsInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CompositionProduiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

/**
 * Production enregistrée (VF-13 → inventaire, ADR 0131) : les ingrédients de la composition prévue de la recette, mis à l'échelle de
 * la <strong>différence</strong> de portions avec la déclaration précédente, sortent du stock ({@code SORTIE_PRODUCTION}) ou y rentrent
 * si la production est corrigée à la baisse ({@code AJUSTEMENT}). L'origine est dérivée de la production et des deux déclarations :
 * un événement rejoué n'écrit rien. Un ingrédient que l'inventaire refuse (denrée retirée, unité inconvertible) est laissé de côté
 * plutôt que de bloquer la saisie de la production (point ouvert de VF-10).
 */
public class ConsignerProductionGestionnaire {

    private static final int DECIMALES = 3;

    private final EnregistrerMouvementGestionnaire enregistrement;
    private final CompositionsInventaire compositions;
    private final Horloge horloge;

    public ConsignerProductionGestionnaire(EnregistrerMouvementGestionnaire enregistrement, CompositionsInventaire compositions,
                                           Horloge horloge) {
        this.enregistrement = enregistrement;
        this.compositions = compositions;
        this.horloge = horloge;
    }

    public void traiter(ConsignerProductionCommande commande) {
        ConsignerProductionCommande.Produite produite = commande.produite();
        BigDecimal precedentes = produite.precedentes().orElse(BigDecimal.ZERO);
        BigDecimal difference = produite.portions().subtract(precedentes);
        if (difference.signum() == 0) {
            return;
        }
        OrigineMouvement origine = new OrigineMouvement(TypeOrigine.PRODUCTION, UUID.nameUUIDFromBytes((commande.production() + ":"
                + precedentes.stripTrailingZeros().toPlainString() + ":" + produite.portions().stripTrailingZeros().toPlainString())
                .getBytes(StandardCharsets.UTF_8)));
        compositions.composition(commande.locataire(), produite.recette()).ifPresent(composition -> composition.ingredients()
                .forEach(ingredient -> sortir(commande, ingredient, new Echelle(difference, composition.portionsBase(), origine))));
    }

    private record Echelle(BigDecimal difference, int portionsBase, OrigineMouvement origine) {
    }

    private void sortir(ConsignerProductionCommande commande, CompositionProduiteVue.Ingredient ingredient, Echelle echelle) {
        BigDecimal quantite = ingredient.quantite().multiply(echelle.difference().abs())
                .divide(BigDecimal.valueOf(echelle.portionsBase()), DECIMALES, RoundingMode.HALF_UP);
        if (quantite.signum() == 0) {
            return;
        }
        boolean estSortie = echelle.difference().signum() > 0;
        try {
            enregistrement.traiter(new EnregistrerMouvementCommande(commande.locataire(), commande.site(),
                    new EnregistrerMouvementCommande.Mouvement(ingredient.denree(), estSortie ? NatureMouvement.SORTIE_PRODUCTION
                            : NatureMouvement.AJUSTEMENT, new QuantiteSaisie(Optional.of(estSortie ? quantite.negate() : quantite),
                            Optional.of(ingredient.unite())), Optional.empty()),
                    new EnregistrerMouvementCommande.Provenance(echelle.origine(), ConsignerPerteGestionnaire.REGISTRE,
                            horloge.maintenant())));
        } catch (ValidationEchouee refus) {
            // Ingrédient non tenu par l'inventaire : la production reste enregistrée ; l'écart paraîtra à la prochaine prise.
            return;
        }
    }
}
