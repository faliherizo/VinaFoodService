package ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.RemplacerSeuilsCommande;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.SeuilsVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.ParametresDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Remplace les règles de détection du tenant sur la version lue (ADR 0196, ADR 0040) : chaque seuil de 1 à 1 000 et chaque fenêtre de
 * 1 à 1 440 minutes, refusés champ par champ ; le remplacement est consigné au journal de configuration.
 */
public class RemplacerSeuilsGestionnaire {

    static final String SEUIL_INVALIDE = "incident.seuil-invalide";
    static final String FENETRE_INVALIDE = "incident.fenetre-invalide";
    static final String ECHECS = "echecsAuthentification";
    static final String EXPORTS = "exports";

    private final ParametresDetectionRepository parametres;
    private final Horloge horloge;
    private final ParametresDetection.Reglages parDefaut;

    public RemplacerSeuilsGestionnaire(ParametresDetectionRepository parametres, Horloge horloge, ParametresDetection.Reglages parDefaut) {
        this.parametres = parametres;
        this.horloge = horloge;
        this.parDefaut = parDefaut;
    }

    /**
     * @throws ValidationEchouee règle absente, seuil ou fenêtre hors bornes
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente version dépassée
     */
    @ModificationConfiguration(domaine = "incident.seuils.definir")
    public SeuilsVue traiter(RemplacerSeuilsCommande commande) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        Optional<RegleDetection> echecs = regle(ECHECS, commande.echecsAuthentification(), erreurs);
        Optional<RegleDetection> exports = regle(EXPORTS, commande.exports(), erreurs);
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        ParametresDetection.Reglages reglages = new ParametresDetection.Reglages(echecs.orElseThrow(), exports.orElseThrow());
        ParametresDetection courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresDetection.parDefaut(commande.locataire(), parDefaut));
        courants.remplacer(reglages, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return SeuilsVue.de(reglages, courants.revision().version().numero(), false);
    }

    private static Optional<RegleDetection> regle(String champ, RemplacerSeuilsCommande.RegleSaisie saisie, List<ErreurChamp> erreurs) {
        Integer seuil = saisie == null ? null : saisie.seuil();
        Integer fenetre = saisie == null ? null : saisie.fenetreMinutes();
        boolean seuilAdmis = seuil != null && RegleDetection.seuilAdmis(seuil);
        boolean fenetreAdmise = fenetre != null && RegleDetection.fenetreAdmise(Duration.ofMinutes(fenetre));
        if (!seuilAdmis) {
            erreurs.add(new ErreurChamp(champ + ".seuil", SEUIL_INVALIDE));
        }
        if (!fenetreAdmise) {
            erreurs.add(new ErreurChamp(champ + ".fenetreMinutes", FENETRE_INVALIDE));
        }
        return seuilAdmis && fenetreAdmise ? Optional.of(new RegleDetection(seuil, Duration.ofMinutes(fenetre))) : Optional.empty();
    }
}
