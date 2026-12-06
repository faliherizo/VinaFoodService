package ca.vinaitsolution.vinafoodservice.inventaire.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CongelerCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ReferencesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SurplusInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.RegistreLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LieuInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SurplusInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Lot;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.BornesQuantite;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Emplacement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RoleReference;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

/**
 * Valide une congélation (VF-12, EF-44) et rapporte toutes les erreurs à la fois, une par champ : produit (un surplus du site encore
 * utilisable, ou une denrée active et un lot non congelé de ce site), quantité, jour de congélation (aujourd'hui ou dans les 7 jours
 * passés), durée de conservation en vigueur du référentiel du tenant, lieu de stockage du site, précision de l'emplacement.
 */
public class CongelationValidation {

    public static final String PRODUIT_REQUIS = "inventaire.congelation.produit-requis";
    public static final String DATE_HORS_BORNES = "inventaire.congelation.date-hors-bornes";
    public static final String SURPLUS_INCONNU = "inventaire.surplus.inconnu";
    public static final String SURPLUS_PERIME = "inventaire.surplus.perime";
    public static final String LOT_DEJA_CONGELE = "inventaire.lot.deja-congele";
    static final int JOURS_EN_ARRIERE = 7;

    private final LotValidation lots;
    private final Sources sources;
    private final Horloge horloge;

    /** Durées de conservation du tenant, surplus de production et lots du site. */
    public record Sources(ReferencesInventaire references, SurplusInventaire surplus, RegistreLots lots) {
    }

    public CongelationValidation(LotValidation lots, Sources sources, Horloge horloge) {
        this.lots = lots;
        this.sources = sources;
        this.horloge = horloge;
    }

    /** @throws ValidationEchouee sur les champs de la saisie, toutes les erreurs à la fois */
    public CongelationValidee valider(CongelerCommande commande) {
        ErreursValidation erreurs = new ErreursValidation();
        CongelerCommande.Rangement rangement = commande.rangement();
        LocalDate congeleLe = rangement.congeleLe().orElseGet(horloge::aujourdhui);
        if (horsBornes(congeleLe)) {
            erreurs.ajouter("congeleLe", DATE_HORS_BORNES);
        }
        Optional<DureeConservation> duree = rangement.duree().flatMap(id -> duree(commande.locataire(), id));
        if (duree.isEmpty()) {
            erreurs.ajouter("dureeId", DureeConservation.DUREE_INCONNUE);
        }
        Optional<LieuInventaireVue> lieu = rangement.lieu().flatMap(id -> lots.lieux().lieu(commande.locataire(), commande.site(), id));
        if (lieu.isEmpty()) {
            erreurs.ajouter("lieuId", LotValidation.LIEU_INCONNU);
        }
        if (rangement.precision().map(String::strip).map(String::length).orElse(0) > Emplacement.PRECISION_MAX) {
            erreurs.ajouter("precision", Emplacement.PRECISION_TROP_LONGUE);
        }
        Optional<CongelationValidee.Produit> produit = produit(commande, congeleLe, erreurs);
        erreurs.verifier();
        return new CongelationValidee(produit.orElseThrow(), new Congelation.Conservation(congeleLe, rangement.duree().orElseThrow(),
                duree.orElseThrow()), new Emplacement(new LieuId(lieu.orElseThrow().id()), lieu.orElseThrow().nom(), rangement.precision()));
    }

    private boolean horsBornes(LocalDate congeleLe) {
        LocalDate aujourdhui = horloge.aujourdhui();
        return congeleLe.isAfter(aujourdhui) || congeleLe.isBefore(aujourdhui.minusDays(JOURS_EN_ARRIERE));
    }

    private Optional<DureeConservation> duree(LocataireId locataire, DureeId duree) {
        return sources.references().valeurs(locataire, RoleReference.DUREES_CONSERVATION).stream()
                .filter(valeur -> valeur.id().equals(duree.valeur()) && valeur.estEnVigueur()).findFirst()
                .flatMap(valeur -> DureeConservation.lire(valeur.code()));
    }

    private Optional<CongelationValidee.Produit> produit(CongelerCommande commande, LocalDate congeleLe, ErreursValidation erreurs) {
        CongelerCommande.Produit produit = commande.produit();
        if (produit.surplus().isPresent() == produit.denree().isPresent()) {
            erreurs.ajouter("produit", PRODUIT_REQUIS);
            return Optional.empty();
        }
        return produit.surplus().isPresent() ? surplus(commande, congeleLe, erreurs) : denree(commande, erreurs);
    }

    private Optional<CongelationValidee.Produit> surplus(CongelerCommande commande, LocalDate congeleLe, ErreursValidation erreurs) {
        CongelerCommande.Produit produit = commande.produit();
        Optional<SurplusInventaireVue> surplus = sources.surplus().surplus(commande.locataire(), produit.surplus().orElseThrow())
                .filter(candidat -> candidat.siteId().equals(commande.site().valeur()));
        if (surplus.isEmpty()) {
            erreurs.ajouter("surplusId", SURPLUS_INCONNU);
        } else if (surplus.get().utiliserAuPlusTard().isBefore(congeleLe)) {
            erreurs.ajouter("surplusId", SURPLUS_PERIME);
        }
        Optional<BigDecimal> portions = produit.quantite().valeur();
        if (!BornesQuantite.estPositive(portions)) {
            erreurs.ajouter("quantite", BornesQuantite.QUANTITE_INVALIDE);
            return Optional.empty();
        }
        return surplus.map(vue -> new CongelationValidee.Produit(Optional.of(vue), Optional.empty(), Optional.empty(), portions.get()));
    }

    private Optional<CongelationValidee.Produit> denree(CongelerCommande commande, ErreursValidation erreurs) {
        CongelerCommande.Produit produit = commande.produit();
        Optional<DenreeInventaireVue> denree = lots.denreeActive(commande.locataire(), produit.denree(), erreurs);
        Optional<BigDecimal> quantite = QuantiteValidation.enUnitePrincipale(denree, produit.quantite(), BornesQuantite::estPositive,
                erreurs);
        Optional<Lot> lot = produit.lot().flatMap(id -> sources.lots().lot(commande.locataire(), id))
                .filter(candidat -> candidat.creation().site().equals(commande.site())
                        && produit.denree().equals(Optional.of(candidat.denree())));
        if (produit.lot().isPresent() && lot.isEmpty()) {
            erreurs.ajouter("lotId", LotValidation.LOT_INCONNU);
        } else if (lot.flatMap(Lot::congeleLe).isPresent()) {
            erreurs.ajouter("lotId", LOT_DEJA_CONGELE);
        }
        return denree.flatMap(vue -> quantite.map(valeur -> new CongelationValidee.Produit(Optional.empty(), Optional.of(vue), lot, valeur)));
    }
}
