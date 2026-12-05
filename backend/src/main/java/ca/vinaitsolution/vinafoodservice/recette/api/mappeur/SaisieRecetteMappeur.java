package ca.vinaitsolution.vinafoodservice.recette.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.BrouillonRecetteDemande;
import ca.vinaitsolution.vinafoodservice.recette.api.dto.RecettesDemande;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.ModifierBrouillonCommande;
import ca.vinaitsolution.vinafoodservice.recette.application.requete.ListerRecettesRequete;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ContenuVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Substitutions;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Demandes de l'API vers les requêtes et les saisies des commandes, sans validation métier : une liste absente est vide, un
 * élément nul écarté. Seuls l'état et la longueur de la recherche, propres à la requête, sont lus ici.
 */
public final class SaisieRecetteMappeur {

    static final String ETAT_INVALIDE = "recette.etat.invalide";
    static final String RECHERCHE_INVALIDE = "recette.recherche.invalide";
    static final String SUBSTITUTION_INVALIDE = "recette.substitution.invalide";
    private static final int RECHERCHE_MAX = 100;
    private static final Pattern SUBSTITUTION = Pattern.compile(
            "([1-9][0-9]?):([0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12})");

    private SaisieRecetteMappeur() {
    }

    public static ListerRecettesRequete requete(LocataireId locataire, RecettesDemande demande) {
        Optional<String> recherche = Optional.ofNullable(demande.recherche()).filter(texte -> !texte.isBlank());
        if (recherche.filter(texte -> texte.length() > RECHERCHE_MAX || texte.chars().anyMatch(Character::isISOControl)).isPresent()) {
            throw ValidationEchouee.surLeChamp("recherche", RECHERCHE_INVALIDE);
        }
        return new ListerRecettesRequete(locataire, new ListerRecettesRequete.Filtres(recherche, Optional.ofNullable(demande.typePlatId()),
                Optional.ofNullable(demande.allergeneExcluId()), etat(demande.etat())),
                new Pagination(Objects.requireNonNullElse(demande.page(), 1),
                        Objects.requireNonNullElse(demande.taille(), Pagination.TAILLE_PAR_DEFAUT)));
    }

    private static Optional<EtatRecette> etat(String saisi) {
        if (saisi == null || saisi.isBlank()) {
            return Optional.empty();
        }
        return Optional.of(Arrays.stream(EtatRecette.values()).filter(etat -> etat.name().equals(saisi)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("etat", ETAT_INVALIDE)));
    }

    public static ModifierBrouillonCommande.Saisie brouillon(BrouillonRecetteDemande demande) {
        return new ModifierBrouillonCommande.Saisie(
                new ModifierBrouillonCommande.Portionnement(Optional.ofNullable(demande.portionsBase()),
                        Optional.ofNullable(demande.portion()).map(portion -> new ModifierBrouillonCommande.Portion(
                                Optional.ofNullable(portion.valeur()), Optional.ofNullable(portion.uniteId()))),
                        Optional.ofNullable(demande.pertePreparation()), Optional.ofNullable(demande.perteCuisson())),
                new ModifierBrouillonCommande.Cuisson(Optional.ofNullable(demande.modeCuissonId()),
                        Optional.ofNullable(demande.tempsPreparation()), Optional.ofNullable(demande.tempsCuisson()),
                        Optional.ofNullable(demande.temperatureCuisson())),
                new ModifierBrouillonCommande.Maintien(Optional.ofNullable(demande.consigneMaintien()),
                        Optional.ofNullable(demande.temperatureMaintien()), Optional.ofNullable(demande.dureeMaintien())),
                lignes(demande));
    }

    private static ModifierBrouillonCommande.Lignes lignes(BrouillonRecetteDemande demande) {
        return new ModifierBrouillonCommande.Lignes(
                liste(demande.ingredients()).stream().map(ingredient -> new ModifierBrouillonCommande.IngredientSaisi(
                        Optional.ofNullable(ingredient.denreeId()), Optional.ofNullable(ingredient.quantite()),
                        Optional.ofNullable(ingredient.uniteId()), Optional.ofNullable(ingredient.precision()),
                        liste(ingredient.substituts()).stream().map(substitut -> new ModifierBrouillonCommande.SubstitutSaisi(
                                Optional.ofNullable(substitut.denreeId()), Optional.ofNullable(substitut.quantite()),
                                Optional.ofNullable(substitut.uniteId()))).toList())).toList(),
                liste(demande.etapes()),
                liste(demande.ustensiles()).stream().map(ustensile -> new ModifierBrouillonCommande.UstensileSaisi(
                        Optional.ofNullable(ustensile.ustensileId()), Optional.ofNullable(ustensile.nombre()))).toList());
    }

    private static <T> List<T> liste(List<T> recue) {
        return recue == null ? List.of() : recue.stream().filter(Objects::nonNull).toList();
    }

    /**
     * Composantes choisies, chacune {@code rang:denreeId} (EF-02) : au plus une par rang, au plus {@value ContenuVersion#INGREDIENTS_MAX}.
     *
     * @throws ValidationEchouee sur {@code substitution} si une valeur est mal formée ou un rang répété
     */
    public static Substitutions substitutions(List<String> saisies) {
        List<String> recues = liste(saisies);
        if (recues.size() > ContenuVersion.INGREDIENTS_MAX) {
            throw ValidationEchouee.surLeChamp("substitution", SUBSTITUTION_INVALIDE);
        }
        Map<Integer, DenreeId> parRang = new HashMap<>();
        for (String saisie : recues) {
            Matcher lu = SUBSTITUTION.matcher(saisie);
            if (!lu.matches() || parRang.put(Integer.valueOf(lu.group(1)), new DenreeId(UUID.fromString(lu.group(2)))) != null) {
                throw ValidationEchouee.surLeChamp("substitution", SUBSTITUTION_INVALIDE);
            }
        }
        return new Substitutions(parRang);
    }
}
