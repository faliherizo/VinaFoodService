package ca.vinaitsolution.vinafoodservice.traiteur.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.RemplacerImputationTraiteurCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ReferencesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ReferenceTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CategorieImputation;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ForfaitParPersonne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * Lit les paramètres d'imputation saisis (ADR 0176) : catégorie connue, au plus {@value ImputationTraiteur#FORFAITS_MAX} forfaits,
 * chacun d'un type de service en vigueur du catalogue désigné, une fois, d'un montant admis. Toutes les erreurs sont rendues
 * ensemble, par champ ({@code forfaits[i].…}).
 */
public record LectureImputation(ReferencesTraiteur references) {

    static final String FORFAITS = "forfaits";
    static final String TROP_DE_FORFAITS = "traiteur.imputation.forfaits-trop-nombreux";
    static final String TYPE_INCONNU = "traiteur.imputation.type-inconnu";
    static final String TYPE_EN_DOUBLE = "traiteur.imputation.type-en-double";

    public LectureImputation {
        Objects.requireNonNull(references, "references");
    }

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee si la saisie est invalide */
    public ImputationTraiteur.Reglages lire(LocataireId locataire, RemplacerImputationTraiteurCommande.Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CategorieImputation> categorie = erreurs.champ(() -> CategorieImputation.lire(saisie.categorie()));
        if (saisie.forfaits().size() > ImputationTraiteur.FORFAITS_MAX) {
            erreurs.ajouter(FORFAITS, TROP_DE_FORFAITS);
            erreurs.verifier();
        }
        Set<UUID> enVigueur = typesEnVigueur(locataire);
        Set<UUID> vus = new HashSet<>();
        List<Optional<ForfaitParPersonne>> forfaits = IntStream.range(0, saisie.forfaits().size())
                .mapToObj(rang -> forfait(rang, saisie.forfaits().get(rang), new Contexte(enVigueur, vus, erreurs))).toList();
        erreurs.verifier();
        return new ImputationTraiteur.Reglages(categorie.orElseThrow(), forfaits.stream().map(Optional::orElseThrow).toList());
    }

    /** Types admis, types déjà vus et erreurs collectées. */
    private record Contexte(Set<UUID> enVigueur, Set<UUID> vus, ErreursValidation erreurs) {
    }

    private static Optional<ForfaitParPersonne> forfait(int rang, RemplacerImputationTraiteurCommande.Forfait saisi, Contexte contexte) {
        String prefixe = FORFAITS + "[" + rang + "].";
        UUID type = saisi.typeTraiteurId();
        boolean estTypeAdmis = type != null && contexte.enVigueur().contains(type);
        if (!estTypeAdmis) {
            contexte.erreurs().ajouter(prefixe + "typeTraiteurId", TYPE_INCONNU);
        } else if (!contexte.vus().add(type)) {
            contexte.erreurs().ajouter(prefixe + "typeTraiteurId", TYPE_EN_DOUBLE);
        }
        boolean estMontantAdmis = ForfaitParPersonne.estAdmis(saisi.montantParPersonne());
        if (!estMontantAdmis) {
            contexte.erreurs().ajouter(prefixe + "montantParPersonne", ForfaitParPersonne.INVALIDE);
        }
        if (!estTypeAdmis || !estMontantAdmis) {
            return Optional.empty();
        }
        return Optional.of(new ForfaitParPersonne(new TypeTraiteurId(type), saisi.montantParPersonne()));
    }

    private Set<UUID> typesEnVigueur(LocataireId locataire) {
        return references.valeurs(locataire, ReferencesTraiteur.ROLE_TYPES).orElseGet(List::of).stream()
                .filter(ReferenceTraiteurVue::estEnVigueur).map(ReferenceTraiteurVue::id).collect(Collectors.toSet());
    }
}
