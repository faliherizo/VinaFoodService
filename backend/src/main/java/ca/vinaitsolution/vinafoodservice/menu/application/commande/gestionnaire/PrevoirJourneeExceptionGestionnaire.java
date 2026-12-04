package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.PrevoirJourneeExceptionCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.JourneesThematiques;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.CycleMenusRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.JourneeThematiqueId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.Optional;
import java.util.UUID;

/**
 * Prévoit ou remplace la journée d'exception d'un jour du cycle (VF-07b, CA-9, EF-19) : une journée thématique en vigueur du
 * catalogue que le tenant a désigné ; aucune n'est connue du logiciel (ADR 0005).
 */
public class PrevoirJourneeExceptionGestionnaire {

    static final String JOURNEE_INCONNUE = "menu.exception.journee-inconnue";

    private final CycleMenusRepository cycles;
    private final JourneesThematiques journees;
    private final PorteeUtilisateur portee;

    public PrevoirJourneeExceptionGestionnaire(CycleMenusRepository cycles, JourneesThematiques journees, PorteeUtilisateur portee) {
        this.cycles = cycles;
        this.journees = journees;
        this.portee = portee;
    }

    public void traiter(PrevoirJourneeExceptionCommande commande) {
        CycleMenus cycle = cycles.charger(commande.locataire(), commande.cycle())
                .filter(trouve -> portee.autorise(PermissionMenu.ECRIRE.code(), trouve.site().valeur().toString()))
                .orElseThrow(CycleIntrouvable::new);
        ErreursValidation erreurs = new ErreursValidation();
        if (!cycle.contientLeJour(commande.jour())) {
            erreurs.ajouter("jour", CycleMenus.JOUR_HORS_CYCLE);
        }
        Optional<UUID> journee = commande.journeeThematiqueId().filter(id -> estEnVigueur(commande.locataire(), id));
        if (journee.isEmpty()) {
            erreurs.ajouter("journeeThematiqueId", JOURNEE_INCONNUE);
        }
        erreurs.verifier();
        cycle.prevoirException(commande.jour(), new JourneeThematiqueId(journee.orElseThrow()));
        cycles.mettreAJour(cycle);
    }

    private boolean estEnVigueur(LocataireId locataire, UUID journee) {
        return journees.journees(locataire).stream().anyMatch(connue -> connue.estEnVigueur() && connue.id().equals(journee));
    }
}
