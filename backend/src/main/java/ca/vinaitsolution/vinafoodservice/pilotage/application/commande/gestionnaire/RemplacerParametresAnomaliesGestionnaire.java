package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerParametresAnomaliesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.ParametresAnomaliesValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.VersionAnomaliesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ParametresAnomaliesHorsPortee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Remplace les paramètres de la détection d'anomalies du tenant sur la version lue (EF-63, ADR 0040, ADR 0005) : réservé à qui
 * configure la détection sur tout le tenant ; toutes les erreurs par champ, puis l'écriture conditionnelle ; le remplacement est
 * consigné au journal de configuration.
 */
public class RemplacerParametresAnomaliesGestionnaire {

    private final ParametresAnomaliesRepository parametres;
    private final PorteeUtilisateur portee;
    private final Horloge horloge;

    public RemplacerParametresAnomaliesGestionnaire(ParametresAnomaliesRepository parametres, PorteeUtilisateur portee, Horloge horloge) {
        this.parametres = Objects.requireNonNull(parametres, "parametres");
        this.portee = Objects.requireNonNull(portee, "portee");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * @throws ParametresAnomaliesHorsPortee si {@code pilotage.anomalies.configurer} ne vaut pas sur tout le tenant
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee       sur chaque réglage
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente si la version lue est dépassée
     */
    @ModificationConfiguration(domaine = "pilotage.anomalies.remplacer")
    public VersionAnomaliesVue traiter(RemplacerParametresAnomaliesCommande commande) {
        if (portee.installationsAutorisees(PermissionPilotage.CONFIGURER_ANOMALIES.code()).isPresent()) {
            throw new ParametresAnomaliesHorsPortee();
        }
        ErreursValidation erreurs = new ErreursValidation();
        List<ReglageAnomalie> reglages = ParametresAnomaliesValidation.reglages(commande.reglages(), erreurs);
        erreurs.verifier();
        Map<TypeAnomalie, ReglageAnomalie> saisis = ParametresAnomalies.saisis(reglages);
        ParametresAnomalies courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresAnomalies.parDefaut(commande.locataire()));
        courants.remplacer(saisis, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new VersionAnomaliesVue(courants.revision().version().numero());
    }
}
