package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.inventaire.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ValorisationInventairePubliee;
import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSaisiesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ValorisationInventairePilotage;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Valeur théorique et consommation des sites, lues par le port publié de l'inventaire (VF-51). */
@Component
public class ValorisationInventairePilotageAdaptateur implements ValorisationInventairePilotage {

    private final ValorisationInventairePubliee valorisation;

    public ValorisationInventairePilotageAdaptateur(ValorisationInventairePubliee valorisation) {
        this.valorisation = valorisation;
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    public Map<UUID, BigDecimal> valeurs(LocataireId locataire, Set<UUID> sites, Instant jusqua) {
        return valorisation.valeurs(locataire, sites, jusqua);
    }

    @Override
    @LectureComposeeBornee(borne = "≤ 200 sites ; une requête agrégée, une ligne par site")
    public Map<UUID, BigDecimal> consommations(LocataireId locataire, CriteresSaisiesPilotage criteres) {
        return valorisation.consommations(locataire, new ValorisationInventairePubliee.Fenetre(criteres.sites(), criteres.depuis(),
                criteres.jusqua()));
    }
}
