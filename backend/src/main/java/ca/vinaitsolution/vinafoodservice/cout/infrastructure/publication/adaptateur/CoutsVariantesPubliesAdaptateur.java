package ca.vinaitsolution.vinafoodservice.cout.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CompositionsCout;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsVariantesPublies;
import ca.vinaitsolution.vinafoodservice.cout.application.service.ChiffrageDesRecettes;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.CoutVariantePublieVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;
import org.springframework.stereotype.Component;

import java.util.List;

/** Implémente le port publié des variantes servies : le même chiffrage que la fiche et l'écran du coût (VF-88, VF-89). */
@Component
public class CoutsVariantesPubliesAdaptateur implements CoutsVariantesPublies {

    private final ChiffrageDesRecettes chiffrage;

    public CoutsVariantesPubliesAdaptateur(ChiffrageDesRecettes chiffrage) {
        this.chiffrage = chiffrage;
    }

    @Override
    public List<CoutVariantePublieVue> variantes(LocataireId locataire, Demande demande) {
        if (demande.variantes().isEmpty()) {
            return List.of();
        }
        return chiffrage.chiffrerVariantesServies(locataire, new SiteId(demande.site()), demande.jour(), demande.variantes().stream()
                        .map(variante -> new CompositionsCout.VarianteServie(variante.recette(), variante.choix())).toList()).stream()
                .map(chiffree -> new CoutVariantePublieVue(chiffree.lue().variante().recette(), chiffree.lue().variante().choix(),
                        chiffree.lue().etat().name(), chiffree.cout().map(CoutsPubliesAdaptateur::publie))).toList();
    }
}
