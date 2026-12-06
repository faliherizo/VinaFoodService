package ca.vinaitsolution.vinafoodservice.integration.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.DonneesComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FraicheurComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ChargementComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurComptableRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FraicheurComptable;

/**
 * Port publié à la finance (VF-27, maquette 18) : fin du dernier chargement comptable réussi et du dernier échoué, et retard quand
 * l'échec est le plus récent. Sans connecteur actif, l'écran garde sa fraîcheur provisoire.
 */
public class DonneesComptablesAdaptateur implements DonneesComptables {

    private final ConnecteurComptableRepository connecteurs;
    private final ChargementComptableRepository chargements;

    public DonneesComptablesAdaptateur(ConnecteurComptableRepository connecteurs, ChargementComptableRepository chargements) {
        this.connecteurs = connecteurs;
        this.chargements = chargements;
    }

    @Override
    public FraicheurComptableVue fraicheur(LocataireId locataire) {
        boolean actif = connecteurs.charger(locataire).map(connecteur -> connecteur.parametres().actif()).orElse(false);
        FraicheurComptable fraicheur = chargements.fraicheur(locataire);
        return new FraicheurComptableVue(actif, fraicheur.dernierSucces(), fraicheur.dernierEchec(), fraicheur.estEnRetard());
    }
}
