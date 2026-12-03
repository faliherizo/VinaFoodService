package ca.vinaitsolution.vinafoodservice.incident.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.incident.application.commande.DefinirSeuilsCommande;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.SeuilsDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.SeuilsDetection;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/** Fixe les seuils de détection du tenant (ST-12 a, règle 1) : seuil de 1 à 1 000, fenêtre de 1 à 1 440 minutes. */
public class DefinirSeuilsGestionnaire {

    static final String SEUIL_INVALIDE = "incident.seuil-invalide";
    static final String FENETRE_INVALIDE = "incident.fenetre-invalide";

    private final SeuilsDetectionRepository seuils;

    public DefinirSeuilsGestionnaire(SeuilsDetectionRepository seuils) {
        this.seuils = seuils;
    }

    @ModificationConfiguration(domaine = "incident.seuils.definir")
    public void traiter(DefinirSeuilsCommande commande) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (commande.seuil() == null || !SeuilsDetection.seuilAdmis(commande.seuil())) {
            erreurs.add(new ErreurChamp("seuil", SEUIL_INVALIDE));
        }
        if (commande.fenetreMinutes() == null || !SeuilsDetection.fenetreAdmise(Duration.ofMinutes(commande.fenetreMinutes()))) {
            erreurs.add(new ErreurChamp("fenetreMinutes", FENETRE_INVALIDE));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        seuils.enregistrer(commande.locataire(), new SeuilsDetection(commande.seuil(), Duration.ofMinutes(commande.fenetreMinutes())));
    }
}
