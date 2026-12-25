package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ParametresCoutLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ParametresCoutVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ParametresCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ParametresCoutRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doublure des paramètres du coût par convive (VF-89) ; mêmes garanties que l'adaptateur JPA (suite de contrat). */
public final class ParametresCoutMemoire implements ParametresCoutRepository, ParametresCoutLecture {

    private final Map<LocataireId, ParametresCoutConvive> parametres = new HashMap<>();

    @Override
    public Optional<ParametresCoutConvive> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire));
    }

    @Override
    public void enregistrer(ParametresCoutConvive nouveaux, VersionAgregat versionLue) {
        ParametresCoutConvive courants = charger(nouveaux.locataire()).orElseGet(() -> ParametresCoutConvive.parDefaut(nouveaux.locataire()));
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), nouveaux);
    }

    @Override
    public ParametresCoutVue parametres(LocataireId locataire) {
        ParametresCoutConvive lus = charger(locataire).orElseGet(() -> ParametresCoutConvive.parDefaut(locataire));
        return new ParametresCoutVue(lus.strategie(), lus.revision().version().numero());
    }
}
