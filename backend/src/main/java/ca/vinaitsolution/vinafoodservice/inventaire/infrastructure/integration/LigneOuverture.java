package ca.vinaitsolution.vinafoodservice.inventaire.infrastructure.integration;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.VerdictRepriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.EnregistrerMouvementCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CaracteristiquesLot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.NatureMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Verdict d'une ligne d'inventaire d'ouverture et, si elle est valide, l'entrée qu'elle écrira. */
public record LigneOuverture(VerdictRepriseVue verdict, Optional<Entree> entree) {

    public LigneOuverture {
        Objects.requireNonNull(verdict, "verdict");
        Objects.requireNonNull(entree, "entree");
    }

    /**
     * Entrée d'ouverture : site, denrée, quantité et coût dans l'unité saisie, lot (peut-être sans numéro ni péremption), origine et
     * moment de l'ouverture au site.
     */
    public record Entree(SiteId site, DenreeId denree, QuantiteSaisie quantite, BigDecimal cout, CaracteristiquesLot lot,
                         OrigineMouvement origine, Instant le) {
    }

    /** Commande d'entrée de la ligne ; exige une ligne valide. */
    public EnregistrerMouvementCommande commande(LocataireId locataire, Acteur auteur) {
        Entree valide = entree.orElseThrow();
        return new EnregistrerMouvementCommande(locataire, valide.site(), new EnregistrerMouvementCommande.Mouvement(valide.denree(),
                NatureMouvement.ENTREE, valide.quantite(), Optional.of(valide.cout()), Optional.of(valide.lot())),
                new EnregistrerMouvementCommande.Provenance(valide.origine(), auteur, valide.le()));
    }
}
