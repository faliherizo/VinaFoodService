package ca.vinaitsolution.vinafoodservice.recette.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierFicheRecetteCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.port.ReferencesRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NomMets;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.TypePlatId;

import java.util.Optional;
import java.util.UUID;

/**
 * Valide la fiche d'une recette (EF-01) : nom du mets et type de plat en vigueur ; un type retiré du catalogue reste admis s'il
 * était déjà celui de la recette. Les erreurs s'ajoutent à celles de la commande.
 */
public final class FicheValidation {

    static final String TYPE_INCONNU = "recette.type-plat.inconnu";

    private final ReferencesRecette references;

    public FicheValidation(ReferencesRecette references) {
        this.references = references;
    }

    /** Vide si une erreur a été collectée. */
    public Optional<Recette.Fiche> lire(LocataireId locataire, ModifierFicheRecetteCommande.Saisie saisie, Optional<TypePlatId> actuel,
                                        ErreursValidation erreurs) {
        Optional<NomMets> nom = erreurs.champ(() -> new NomMets(saisie.nom()));
        Optional<UUID> type = saisie.typePlatId().filter(id -> actuel.map(TypePlatId::valeur).filter(id::equals).isPresent()
                || references.enVigueur(locataire, ReferencesRecette.Usage.TYPES_PLAT).contains(id));
        if (type.isEmpty()) {
            erreurs.ajouter("typePlatId", TYPE_INCONNU);
        }
        return nom.flatMap(lu -> type.map(id -> new Recette.Fiche(lu, new TypePlatId(id))));
    }
}
