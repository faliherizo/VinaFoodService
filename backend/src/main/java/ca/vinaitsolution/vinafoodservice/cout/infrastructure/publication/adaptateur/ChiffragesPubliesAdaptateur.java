package ca.vinaitsolution.vinafoodservice.cout.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.ChiffragesPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.ChiffragePublieVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutRecetteVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.LigneCoutVue;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.OffreRetenueVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.List;

/** Implémente le port publié du chiffrage détaillé : le même chiffrage que l'écran du coût, ligne par ligne (ADR 0116, 0152). */
@Component
public class ChiffragesPubliesAdaptateur implements ChiffragesPublies {

    private final ChiffrageDesRecettes chiffrage;

    public ChiffragesPubliesAdaptateur(ChiffrageDesRecettes chiffrage) {
        this.chiffrage = chiffrage;
    }

    @Override
    public List<ChiffragePublieVue> chiffrages(LocataireId locataire, CoutsPublies.Demande demande) {
        return chiffrage.chiffrer(locataire, new SiteId(demande.site()), demande.jour(), demande.recettes()).stream()
                .map(ChiffragesPubliesAdaptateur::publie).toList();
    }

    static ChiffragePublieVue publie(CoutRecetteVue cout) {
        return new ChiffragePublieVue(cout.recette().id(), cout.recette().nom(), cout.recette().portionsBase(),
                cout.lignes().stream().map(ChiffragesPubliesAdaptateur::ingredient).toList());
    }

    private static ChiffragePublieVue.IngredientChiffreVue ingredient(LigneCoutVue ligne) {
        return new ChiffragePublieVue.IngredientChiffreVue(ligne.denree().id(), ligne.denree().nom(), ligne.denree().unitePrincipaleId(),
                ligne.denree().quantite(), ligne.offre().map(OffreRetenueVue::coutUnitaire));
    }
}
