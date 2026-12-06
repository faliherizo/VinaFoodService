package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.LireParametresAlertesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.DenreePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ParametresAlertesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Paramètres des alertes du tenant (EF-47), ou ceux par défaut à la version 0 ; chaque niveau critique nomme sa denrée. */
public class LireParametresAlertesGestionnaire {

    private final ParametresAlertesRepository parametres;
    private final DenreesPilotage denrees;

    public LireParametresAlertesGestionnaire(ParametresAlertesRepository parametres, DenreesPilotage denrees) {
        this.parametres = Objects.requireNonNull(parametres, "parametres");
        this.denrees = Objects.requireNonNull(denrees, "denrees");
    }

    /** Au plus cinq réglages et {@value ParametresAlertes#NIVEAUX_MAX} niveaux critiques. */
    @ReferentielBorne
    public ParametresAlertesVue traiter(LireParametresAlertesRequete requete) {
        ParametresAlertes courants = parametres.charger(requete.locataire())
                .orElseGet(() -> ParametresAlertes.parDefaut(requete.locataire()));
        Map<UUID, DenreePilotageVue> nommees = denrees.denrees(requete.locataire(), courants.niveaux().stream()
                .map(NiveauCritique::denree).collect(Collectors.toSet()));
        return new ParametresAlertesVue(courants.reglages(), courants.niveaux().stream()
                .map(niveau -> new ParametresAlertesVue.NiveauVue(niveau.denree(), Optional.ofNullable(nommees.get(niveau.denree())),
                        niveau.site(), niveau.quantite())).toList(), courants.revision().version().numero());
    }
}
