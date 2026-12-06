package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.port.FournisseursConnectables;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerConnecteursRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurNommeVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FournisseurConnectableVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Tableau de bord des connecteurs (VF-28) : réglage et santé de chacun, nommé par son fournisseur ; lecture sur tout le tenant. */
public class ListerConnecteursGestionnaire {

    private final ConnecteurLecture lecture;
    private final FournisseursConnectables fournisseurs;
    private final PorteeEchanges portee;

    public ListerConnecteursGestionnaire(ConnecteurLecture lecture, FournisseursConnectables fournisseurs, PorteeEchanges portee) {
        this.lecture = lecture;
        this.fournisseurs = fournisseurs;
        this.portee = portee;
    }

    public Page<ConnecteurNommeVue> traiter(ListerConnecteursRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        Map<UUID, FournisseurConnectableVue> noms = fournisseurs.fournisseurs(requete.locataire()).stream()
                .collect(Collectors.toMap(FournisseurConnectableVue::id, Function.identity(), (premier, second) -> premier));
        return lecture.connecteurs(requete.locataire(), requete.pagination()).convertir(connecteur -> {
            Optional<FournisseurConnectableVue> nom = Optional.ofNullable(noms.get(connecteur.fournisseur()));
            return new ConnecteurNommeVue(connecteur, nom.map(FournisseurConnectableVue::code).orElse(""),
                    nom.map(FournisseurConnectableVue::nom).orElse(""));
        });
    }
}
