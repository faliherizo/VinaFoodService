package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AvisAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.MesAvisRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AvisAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MesAvisVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AvisAlerte;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/** Mes avis d'alertes, du plus récent au plus ancien, avec le nom de leur site et le nombre de non lus (VF-50). */
public class MesAvisGestionnaire {

    private final AvisAlertesLecture avis;
    private final SitesPilotage sites;

    public MesAvisGestionnaire(AvisAlertesLecture avis, SitesPilotage sites) {
        this.avis = Objects.requireNonNull(avis, "avis");
        this.sites = Objects.requireNonNull(sites, "sites");
    }

    @LectureComposeeBornee(borne = "une page de ≤ 100 avis et le compte des non lus")
    public MesAvisVue traiter(MesAvisRequete requete) {
        String destinataire = requete.lecteur().sujet();
        Page<AvisAlerte> page = avis.avis(requete.locataire(), destinataire, requete.pagination());
        Map<UUID, String> noms = sites.sites(requete.locataire()).stream().collect(Collectors.toMap(SitePilotageVue::id, SitePilotageVue::nom));
        return new MesAvisVue(page.convertir(lu -> new AvisAlerteVue(lu, Optional.ofNullable(noms.get(lu.objet().site())))),
                avis.nonLus(requete.locataire(), destinataire));
    }
}
