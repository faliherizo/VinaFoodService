package ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.RemplacerParametresQuantitesCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresRemplacesVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategieQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumQuantites;

import java.util.Optional;

/**
 * Remplace les paramètres des quantités recommandées du tenant sur la version lue (VF-18 ; ADR 0040, 0104) : toutes les erreurs par
 * champ, puis l'écriture conditionnelle ; le remplacement est consigné au journal de configuration.
 */
public class RemplacerParametresQuantitesGestionnaire {

    static final String DEDUCTION_ABSENTE = "prevision.quantites.parametres.deduction-absente";

    private final ParametresQuantitesRepository parametres;
    private final Horloge horloge;

    public RemplacerParametresQuantitesGestionnaire(ParametresQuantitesRepository parametres, Horloge horloge) {
        this.parametres = parametres;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "prevision.parametres-quantites.remplacer")
    public ParametresRemplacesVue traiter(RemplacerParametresQuantitesCommande commande) {
        ParametresQuantites.Reglage reglage = reglage(commande.reglage());
        ParametresQuantites courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresQuantites.parDefaut(commande.locataire()));
        courants.remplacer(reglage, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new ParametresRemplacesVue(courants.revision().version().numero());
    }

    private static ParametresQuantites.Reglage reglage(RemplacerParametresQuantitesCommande.Reglage saisi) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeStrategieQuantites> strategie = erreurs.champ(() -> CodeStrategieQuantites.depuis(saisi.strategie()));
        Optional<FenetreQuantites> fenetre = erreurs.champ(() -> new FenetreQuantites(saisi.fenetreJours()));
        Optional<MinimumQuantites> minimum = erreurs.champ(() -> new MinimumQuantites(saisi.minimumObservations()));
        Optional<Boolean> deduire = erreurs.champ(() -> deduction(saisi.deduireSurplus()));
        erreurs.verifier();
        return new ParametresQuantites.Reglage(strategie.orElseThrow(), fenetre.orElseThrow(), minimum.orElseThrow(),
                deduire.orElseThrow());
    }

    private static Boolean deduction(Boolean saisie) {
        if (saisie == null) {
            throw ValidationEchouee.surLeChamp("deduireSurplus", DEDUCTION_ABSENTE);
        }
        return saisie;
    }
}
