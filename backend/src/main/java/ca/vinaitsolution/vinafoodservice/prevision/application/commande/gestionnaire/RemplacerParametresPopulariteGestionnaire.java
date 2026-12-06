package ca.vinaitsolution.vinafoodservice.prevision.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.prevision.application.commande.RemplacerParametresPopulariteCommande;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresRemplacesVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategiePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EcartSaison;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetrePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumPopularite;

import java.util.Optional;

/**
 * Remplace les paramètres de la popularité du tenant sur la version lue (VF-17 ; ADR 0040, 0104) : toutes les erreurs par champ,
 * puis l'écriture conditionnelle ; le remplacement est consigné au journal de configuration.
 */
public class RemplacerParametresPopulariteGestionnaire {

    private final ParametresPopulariteRepository parametres;
    private final Horloge horloge;

    public RemplacerParametresPopulariteGestionnaire(ParametresPopulariteRepository parametres, Horloge horloge) {
        this.parametres = parametres;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "prevision.parametres-popularite.remplacer")
    public ParametresRemplacesVue traiter(RemplacerParametresPopulariteCommande commande) {
        ParametresPopularite.Reglage reglage = reglage(commande.reglage());
        ParametresPopularite courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresPopularite.parDefaut(commande.locataire()));
        courants.remplacer(reglage, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new ParametresRemplacesVue(courants.revision().version().numero());
    }

    private static ParametresPopularite.Reglage reglage(RemplacerParametresPopulariteCommande.Reglage saisi) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<CodeStrategiePopularite> strategie = erreurs.champ(() -> CodeStrategiePopularite.depuis(saisi.strategie()));
        Optional<FenetrePopularite> fenetre = erreurs.champ(() -> new FenetrePopularite(saisi.fenetreJours()));
        Optional<EcartSaison> saison = erreurs.champ(() -> new EcartSaison(saisi.ecartSaisonJours()));
        Optional<MinimumPopularite> minimum = erreurs.champ(() -> new MinimumPopularite(saisi.minimumObservations()));
        erreurs.verifier();
        return new ParametresPopularite.Reglage(strategie.orElseThrow(), fenetre.orElseThrow(), saison.orElseThrow(),
                minimum.orElseThrow());
    }
}
