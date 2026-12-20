package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireProfilODataRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ProfilODataVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ProfilODataRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NomOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.Map;
import java.util.stream.Collectors;

/**
 * Profil OData du connecteur comptable (VF-47, ADR 0175) : fonction administrative sur tout le tenant, comme le réglage du connecteur ;
 * le profil par défaut (version 0) tant qu'aucun n'est enregistré.
 */
public class LireProfilODataGestionnaire {

    private final ProfilODataRepository profils;
    private final PorteeEchanges portee;

    public LireProfilODataGestionnaire(ProfilODataRepository profils, PorteeEchanges portee) {
        this.profils = profils;
        this.portee = portee;
    }

    @LectureComposeeBornee(borne = "un profil par tenant : 6 collections et 17 champs logiques, énumérés par le code")
    public ProfilODataVue traiter(LireProfilODataRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.CONNECTER);
        ProfilOData profil = profils.charger(requete.locataire()).orElseGet(() -> ProfilOData.parDefaut(requete.locataire()));
        ProfilOData.Contenu contenu = profil.contenu();
        return new ProfilODataVue(parCode(contenu.collections()), parCode(contenu.champs()), contenu.filtreIncremental().valeur(),
                contenu.envoiSecret().name(), profil.revision().version().numero());
    }

    private static <K extends Enum<K>> Map<String, String> parCode(Map<K, NomOData> noms) {
        return noms.entrySet().stream().collect(Collectors.toMap(entree -> entree.getKey().name(), entree -> entree.getValue().valeur()));
    }
}
