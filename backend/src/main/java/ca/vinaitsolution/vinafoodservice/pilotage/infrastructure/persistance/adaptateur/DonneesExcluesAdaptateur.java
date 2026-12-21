package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.DonneesExclues;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.DonneeExclueVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.DonneeExclue;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.TraitementsAnomaliesDepot;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Données des repas exclues des calculs, publiées par le pilotage (VF-39, ADR 0167) : une requête au texte fixe, sous la
 * portée RLS du tenant, sur le dernier traitement de chaque anomalie ; la donnée visée se lit dans la clé de l'anomalie.
 */
@Component
public class DonneesExcluesAdaptateur implements DonneesExclues {

    /** Une clé au-delà de la borne du port : un dépassement se refuse, il ne se tronque pas. */
    private static final Limit UNE_DE_TROP = Limit.of(EXCLUSIONS_MAX + 1);

    private final TraitementsAnomaliesDepot depot;
    private final PorteeLocataire portee;

    public DonneesExcluesAdaptateur(TraitementsAnomaliesDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 200 sites, ≤ 1 100 jours ; ≤ 20 000 données exclues")
    public List<DonneeExclueVue> exclues(LocataireId locataire, Demande demande) {
        if (demande.sites().isEmpty()) {
            return List.of();
        }
        portee.appliquer(locataire);
        List<String> cles = depot.exclues(locataire.valeur(), demande.sites(),
                new TraitementsAnomaliesDepot.Periode(demande.du().toString(), demande.au().toString()), UNE_DE_TROP);
        if (cles.size() > EXCLUSIONS_MAX) {
            throw new IllegalArgumentException("au plus " + EXCLUSIONS_MAX + " données exclues par lecture");
        }
        return cles.stream().map(DonneeExclue::deLaCle).flatMap(Optional::stream)
                .filter(donnee -> demande.sites().contains(donnee.site())).distinct().map(DonneesExcluesAdaptateur::vue).toList();
    }

    static DonneeExclueVue vue(DonneeExclue donnee) {
        return new DonneeExclueVue(DonneeExclueVue.Nature.valueOf(donnee.nature().name()), donnee.site(), donnee.jour(),
                donnee.typeRepas());
    }
}
