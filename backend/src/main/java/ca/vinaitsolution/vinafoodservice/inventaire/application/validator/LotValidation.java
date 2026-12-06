package ca.vinaitsolution.vinafoodservice.inventaire.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LieuxInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.Optional;
import java.util.Set;

/** Refus communs aux lots et à la congélation (EF-34, EF-44) : denrée active du catalogue, lieu de stockage du site. */
public class LotValidation {

    public static final String LIEU_INCONNU = "inventaire.lieu.inconnu";
    public static final String PEREMPTION_REQUISE = "inventaire.lot.peremption-requise";
    public static final String HORS_LOT_INSUFFISANT = "inventaire.lot.quantite-hors-lot-insuffisante";
    public static final String LOT_INCONNU = "inventaire.lot.inconnu";

    private final DenreesInventaire denrees;
    private final LieuxInventaire lieux;

    public LotValidation(DenreesInventaire denrees, LieuxInventaire lieux) {
        this.denrees = denrees;
        this.lieux = lieux;
    }

    /** La denrée active ; sinon l'erreur {@code denreeId} est ajoutée. */
    public Optional<DenreeInventaireVue> denreeActive(LocataireId locataire, Optional<DenreeId> denree, ErreursValidation erreurs) {
        Optional<DenreeInventaireVue> active = denree.flatMap(id -> Optional.ofNullable(denrees.denrees(locataire, Set.of(id)).get(id)))
                .filter(DenreeInventaireVue::estActive);
        if (active.isEmpty()) {
            erreurs.ajouter("denreeId", AjustementValidation.DENREE_INCONNUE);
        }
        return active;
    }

    /** Un lieu saisi doit être un lieu de stockage du site ; sinon l'erreur {@code lieuId} est ajoutée. */
    public void verifierLieu(LocataireId locataire, SiteId site, Optional<LieuId> lieu, ErreursValidation erreurs) {
        if (lieu.isPresent() && lieux.lieu(locataire, site, lieu.get()).isEmpty()) {
            erreurs.ajouter("lieuId", LIEU_INCONNU);
        }
    }

    public LieuxInventaire lieux() {
        return lieux;
    }
}
