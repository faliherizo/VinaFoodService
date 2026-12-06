package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.ConsignerTraiteurCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CompositionsInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CompositionProduiteVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

/**
 * Demande de traiteur servie (VF-30 → inventaire, ADR 0145) : chaque article sort du stock du site ({@code SORTIE_TRAITEUR}) sous
 * une origine {@code TRAITEUR} dérivée de la demande et du rang de l'article — un événement rejoué n'écrit rien. Un mets sort les
 * ingrédients de sa composition prévue mis à l'échelle des portions servies (comme la production, ADR 0131) ; une denrée sort dans
 * son unité. Ce que l'inventaire refuse (denrée retirée, unité inconvertible) est laissé de côté plutôt que d'empêcher le service.
 */
public class ConsignerTraiteurGestionnaire {

    private static final int DECIMALES = 3;

    private final EnregistrerMouvementGestionnaire enregistrement;
    private final CompositionsInventaire compositions;

    public ConsignerTraiteurGestionnaire(EnregistrerMouvementGestionnaire enregistrement, CompositionsInventaire compositions) {
        this.enregistrement = enregistrement;
        this.compositions = compositions;
    }

    public void traiter(ConsignerTraiteurCommande commande) {
        commande.servis().articles().forEach(article -> consigner(commande, article));
    }

    private void consigner(ConsignerTraiteurCommande commande, ConsignerTraiteurCommande.Article article) {
        OrigineMouvement origine = new OrigineMouvement(TypeOrigine.TRAITEUR, UUID.nameUUIDFromBytes(("traiteur:" + commande.demande()
                + ":" + article.rang()).getBytes(StandardCharsets.UTF_8)));
        if (!article.estUnMets()) {
            sortir(commande, new Sortie(new DenreeId(article.objet()), article.quantite(), new UniteId(article.unite().orElseThrow())),
                    origine);
            return;
        }
        compositions.composition(commande.locataire(), new RecetteId(article.objet())).ifPresent(composition -> composition.ingredients()
                .forEach(ingredient -> sortir(commande, sortie(ingredient, article.quantite(), composition.portionsBase()), origine)));
    }

    /** Denrée, quantité positive et unité d'une sortie. */
    private record Sortie(DenreeId denree, BigDecimal quantite, UniteId unite) {
    }

    private static Sortie sortie(CompositionProduiteVue.Ingredient ingredient, BigDecimal portions, int portionsBase) {
        return new Sortie(ingredient.denree(), ingredient.quantite().multiply(portions)
                .divide(BigDecimal.valueOf(portionsBase), DECIMALES, RoundingMode.HALF_UP), ingredient.unite());
    }

    private void sortir(ConsignerTraiteurCommande commande, Sortie sortie, OrigineMouvement origine) {
        if (sortie.quantite().signum() == 0) {
            return;
        }
        try {
            enregistrement.traiter(new EnregistrerMouvementCommande(commande.locataire(), commande.site(),
                    new EnregistrerMouvementCommande.Mouvement(sortie.denree(), NatureMouvement.SORTIE_TRAITEUR,
                            new QuantiteSaisie(Optional.of(sortie.quantite().negate()), Optional.of(sortie.unite())), Optional.empty()),
                    new EnregistrerMouvementCommande.Provenance(origine, commande.servis().par(), commande.servis().le())));
        } catch (ValidationEchouee refus) {
            // Article non tenu par l'inventaire : le service reste enregistré ; l'écart paraîtra à la prochaine prise d'inventaire.
            return;
        }
    }
}
