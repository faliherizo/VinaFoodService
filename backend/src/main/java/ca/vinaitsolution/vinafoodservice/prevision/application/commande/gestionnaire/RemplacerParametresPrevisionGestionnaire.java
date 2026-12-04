package ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.RemplacerParametresPrevisionCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresRemplacesVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPrevisionRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreHistorique;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumObservations;

import java.util.Optional;

/**
 * Remplace les paramètres de prévision du tenant sur la version lue (VF-16, CA-10 ; ADR 0040, 0104) : toutes les erreurs par
 * champ, puis l'écriture conditionnelle ; le remplacement est consigné au journal de configuration.
 */
public class RemplacerParametresPrevisionGestionnaire {

    private final ParametresPrevisionRepository parametres;
    private final Horloge horloge;

    public RemplacerParametresPrevisionGestionnaire(ParametresPrevisionRepository parametres, Horloge horloge) {
        this.parametres = parametres;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "prevision.parametres.remplacer")
    public ParametresRemplacesVue traiter(RemplacerParametresPrevisionCommande commande) {
        ParametresPrevision.Reglage reglage = reglage(commande.reglage());
        ParametresPrevision courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresPrevision.parDefaut(commande.locataire()));
        courants.remplacer(reglage, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new ParametresRemplacesVue(courants.revision().version().numero());
    }

    private static ParametresPrevision.Reglage reglage(RemplacerParametresPrevisionCommande.Reglage saisi) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeStrategie> strategie = erreurs.champ(() -> CodeStrategie.depuis(saisi.strategie()));
        Optional<FenetreHistorique> fenetre = erreurs.champ(() -> new FenetreHistorique(saisi.fenetreJours()));
        Optional<MinimumObservations> minimum = erreurs.champ(() -> new MinimumObservations(saisi.minimumObservations()));
        erreurs.verifier();
        return new ParametresPrevision.Reglage(strategie.orElseThrow(), fenetre.orElseThrow(), minimum.orElseThrow());
    }
}
