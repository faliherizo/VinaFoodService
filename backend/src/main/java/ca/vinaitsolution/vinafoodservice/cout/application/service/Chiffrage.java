package ca.vinaitsolution.vinafoodservice.cout.application.service;

import ca.vinaitsolution.vinafoodservice.cout.application.vue.CompositionVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutLotVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.DenreeCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.LigneCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.OffreRetenueVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.service.CalculCoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.CoutLigne;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.CoutRecette;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.LigneACouter;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Offre;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.math.RoundingMode;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Ce qu'une page de recettes a lu des autres modules — denrées, offres au site, noms des fournisseurs, bornes et devise de tenue du
 * tenant — et qui chiffre puis explique chaque recette de la page (ADR 0104, 0116).
 */
public record Chiffrage(Map<DenreeId, DenreeCoutVue> denrees, Map<DenreeId, List<Offre>> offres, Map<FournisseurId, Optional<String>> fournisseurs,
                        Map<TypePlatId, Bornes> bornes, String devise) {

    private static final int DECIMALES_UNITAIRES = 4;

    public Chiffrage {
        denrees = Map.copyOf(denrees);
        offres = Map.copyOf(offres);
        fournisseurs = Map.copyOf(fournisseurs);
        bornes = Map.copyOf(bornes);
        Objects.requireNonNull(devise, "devise");
    }

    /**
     * Le même chiffrage, réduit aux offres de ces fournisseurs : ceux d'un site quand les offres ont été lues une fois pour les
     * fournisseurs de plusieurs sites (VF-81). Une denrée sans offre retenue est absente, comme d'une lecture au seul site.
     */
    public Chiffrage auxFournisseurs(Set<FournisseurId> retenus) {
        Map<DenreeId, List<Offre>> reduites = new HashMap<>();
        offres.forEach((denree, lues) -> {
            List<Offre> gardees = lues.stream().filter(offre -> retenus.contains(offre.fournisseur())).toList();
            if (!gardees.isEmpty()) {
                reduites.put(denree, gardees);
            }
        });
        return new Chiffrage(denrees, reduites, fournisseurs, bornes, devise);
    }

    public CoutRecetteVue chiffrer(CompositionVue composition, CalculCoutRecette calcul) {
        return expliquer(composition, coutDe(composition, calcul));
    }

    /**
     * Chiffre la composition et le lot de ces portions à produire (VF-88, EF-05) : le coût du lot vient de la somme exacte des lignes,
     * arrondie une seule fois (ADR 0113, 0116).
     */
    public CoutLotVue chiffrerLot(CompositionVue composition, CalculCoutRecette calcul, int portions) {
        CoutRecette cout = coutDe(composition, calcul);
        return new CoutLotVue(expliquer(composition, cout), portions, cout.coutPour(portions));
    }

    private CoutRecette coutDe(CompositionVue composition, CalculCoutRecette calcul) {
        return calcul.chiffrer(composition.portionsBase(), composition.ingredients().stream().map(this::aCouter).toList(), offres);
    }

    private CoutRecetteVue expliquer(CompositionVue composition, CoutRecette cout) {
        return new CoutRecetteVue(new CoutRecetteVue.Recette(composition.recetteId(), composition.nom(), composition.typePlatId(),
                composition.version(), composition.portionsBase()),
                new CoutRecetteVue.Montants(cout.cout(), cout.coutParPortion(), cout.estPartiel(), devise),
                cout.intervalle(Optional.ofNullable(bornes.get(new TypePlatId(composition.typePlatId())))),
                cout.lignes().stream().map(this::expliquer).toList());
    }

    private LigneACouter aCouter(CompositionVue.Ingredient ingredient) {
        DenreeId denree = new DenreeId(ingredient.denreeId());
        return new LigneACouter(ingredient.rang(), denree, Optional.ofNullable(denrees.get(denree))
                .flatMap(connue -> connue.conversions().enUnitePrincipale(ingredient.quantite(), ingredient.uniteId())));
    }

    private LigneCoutVue expliquer(CoutLigne ligne) {
        Optional<DenreeCoutVue> denree = Optional.ofNullable(denrees.get(ligne.ligne().denree()));
        return new LigneCoutVue(ligne.ligne().rang(), new LigneCoutVue.Denree(ligne.ligne().denree().valeur(),
                denree.map(DenreeCoutVue::nom), ligne.ligne().quantite(), denree.map(DenreeCoutVue::unitePrincipaleId)),
                ligne.cout(), ligne.cause(), ligne.offre().map(this::offre));
    }

    private OffreRetenueVue offre(Offre offre) {
        return new OffreRetenueVue(offre.fournisseur().valeur(), fournisseurs.getOrDefault(offre.fournisseur(), Optional.empty()),
                offre.article().valeur(), offre.conditionnement().codeProduit(), offre.conditionnement().format(), offre.prix(),
                offre.coutUnitaire().setScale(DECIMALES_UNITAIRES, RoundingMode.HALF_UP));
    }
}
