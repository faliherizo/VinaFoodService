package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.organisation.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.PartenaireLecture;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.PartenaireVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.FournisseursPilotage;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Noms des partenaires du tenant, lus par le port de l'organisation (VF-51) : un fournisseur est un partenaire. */
@Component
public class FournisseursPilotageAdaptateur implements FournisseursPilotage {

    private final PartenaireLecture partenaires;

    public FournisseursPilotageAdaptateur(PartenaireLecture partenaires) {
        this.partenaires = partenaires;
    }

    @Override
    @ReferentielBorne
    public Map<UUID, String> noms(LocataireId locataire) {
        return partenaires.partenaires(locataire).stream().collect(Collectors.toMap(PartenaireVue::id, PartenaireVue::nom,
                (premier, second) -> premier));
    }
}
