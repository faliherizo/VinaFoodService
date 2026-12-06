package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.ConsignerPerteCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.MouvementsOrigineLecture;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.QuantiteOrigineVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

/**
 * Perte d'une denrée inscrite au registre de la production (VF-13 → inventaire, ADR 0131) : un mouvement {@code PERTE} de toute la
 * quantité, d'origine {@code PERTE} et de l'identifiant de la perte, idempotent. Une correction remplace la perte corrigée : la nouvelle
 * perte s'écrit en entier, et ce que la perte corrigée avait écrit est rendu par un {@code AJUSTEMENT} sous une origine dérivée de
 * celle-ci (« annulation de la perte corrigée »). Chaque perte n'écrivant que sa propre quantité, une correction de correction reste
 * juste. Une perte de mets n'écrit rien : la production a déjà sorti ses ingrédients.
 */
public class ConsignerPerteGestionnaire {

    /** Auteur des mouvements tirés du registre : l'événement ne nomme pas la personne. */
    public static final Acteur REGISTRE = new Acteur("registre-production");

    private final EnregistrerMouvementGestionnaire enregistrement;
    private final MouvementsOrigineLecture origines;
    private final Horloge horloge;

    public ConsignerPerteGestionnaire(EnregistrerMouvementGestionnaire enregistrement, MouvementsOrigineLecture origines, Horloge horloge) {
        this.enregistrement = enregistrement;
        this.origines = origines;
        this.horloge = horloge;
    }

    public void traiter(ConsignerPerteCommande commande) {
        commande.origines().corrige().ifPresent(corrigee -> annuler(commande, corrigee));
        OrigineMouvement origine = new OrigineMouvement(TypeOrigine.PERTE, commande.origines().perte());
        commande.perdue().ifPresent(perdue -> ecrire(commande, perdue.denree(), new QuantiteOrigineVue(perdue.quantite().negate(),
                perdue.unite()), origine));
    }

    /** Rend ce que la perte corrigée a écrit (rien si elle n'a rien écrit). */
    private void annuler(ConsignerPerteCommande commande, UUID corrigee) {
        OrigineMouvement annulation = new OrigineMouvement(TypeOrigine.PERTE,
                UUID.nameUUIDFromBytes(("annulation:" + corrigee).getBytes(StandardCharsets.UTF_8)));
        origines.quantites(commande.locataire(), commande.site(), new OrigineMouvement(TypeOrigine.PERTE, corrigee))
                .forEach((denree, ecrite) -> ecrire(commande, denree, new QuantiteOrigineVue(ecrite.quantite().negate(), ecrite.unite()),
                        annulation));
    }

    private void ecrire(ConsignerPerteCommande commande, DenreeId denree, QuantiteOrigineVue quantite, OrigineMouvement origine) {
        if (quantite.quantite().signum() == 0) {
            return;
        }
        NatureMouvement nature = quantite.quantite().signum() < 0 ? NatureMouvement.PERTE : NatureMouvement.AJUSTEMENT;
        enregistrement.traiter(new EnregistrerMouvementCommande(commande.locataire(), commande.site(),
                new EnregistrerMouvementCommande.Mouvement(denree, nature, new QuantiteSaisie(Optional.of(quantite.quantite()),
                        Optional.of(quantite.unite())), Optional.<BigDecimal>empty()),
                new EnregistrerMouvementCommande.Provenance(origine, REGISTRE, horloge.maintenant())));
    }
}
