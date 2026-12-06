package ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.production.application.commande.RemplacerParametresProductionCommande;
import ca.vinaitsolution.vinafoodservice.production.application.vue.VersionParametresVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ParametresProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SeuilEcart;

import java.util.Optional;

/**
 * Remplace les paramètres de production du tenant sur la version lue (ADR 0040) : toutes les erreurs par champ, puis l'écriture
 * conditionnelle ; le remplacement est consigné au journal de configuration.
 */
public class RemplacerParametresProductionGestionnaire {

    private final ParametresProductionRepository parametres;
    private final Horloge horloge;

    public RemplacerParametresProductionGestionnaire(ParametresProductionRepository parametres, Horloge horloge) {
        this.parametres = parametres;
        this.horloge = horloge;
    }

    @ModificationConfiguration(domaine = "production.parametres.remplacer")
    public VersionParametresVue traiter(RemplacerParametresProductionCommande commande) {
        ParametresProduction.Reglage reglage = reglage(commande.reglage());
        ParametresProduction courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresProduction.parDefaut(commande.locataire()));
        courants.remplacer(reglage, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new VersionParametresVue(courants.revision().version().numero());
    }

    private static ParametresProduction.Reglage reglage(RemplacerParametresProductionCommande.Reglage saisi) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SeuilEcart> seuil = erreurs.champ(() -> new SeuilEcart(saisi.seuilEcartPourcentage()));
        Optional<DureeConservation> duree = erreurs.champ(() -> new DureeConservation(saisi.dureeConservationSurplusJours()));
        erreurs.verifier();
        return new ParametresProduction.Reglage(seuil.orElseThrow(), duree.orElseThrow());
    }
}
