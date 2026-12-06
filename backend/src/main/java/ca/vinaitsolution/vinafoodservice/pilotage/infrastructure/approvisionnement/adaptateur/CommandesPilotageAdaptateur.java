package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.approvisionnement.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandesPubliees;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.CommandesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.CommandesSitePilotageVue;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Décompte des commandes par site, publié par l'approvisionnement (VF-09). */
@Component
public class CommandesPilotageAdaptateur implements CommandesPilotage {

    private final CommandesPubliees commandes;

    public CommandesPilotageAdaptateur(CommandesPubliees commandes) {
        this.commandes = commandes;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    public List<CommandesSitePilotageVue> commandes(LocataireId locataire, Set<UUID> sites, LocalDate aujourdhui) {
        return commandes.decomptes(locataire, sites, aujourdhui).stream()
                .map(site -> new CommandesSitePilotageVue(site.siteId(), site.aValider(), site.envoyees())).toList();
    }
}
