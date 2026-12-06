package ca.vinaitsolution.vinafoodservice.inventaire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.LigneComptage;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseDejaEnCours;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseTerminee;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.EtatPrise;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Prises en mémoire : une seule en cours par site et tenant, une prise terminée ne change plus (comme l'index et le déclencheur). */
public class PriseInventaireRepositoryMemoire implements PriseInventaireRepository {

    private final Map<PriseId, PriseInventaire> prises = new LinkedHashMap<>();

    @Override
    public synchronized Optional<PriseInventaire> charger(LocataireId locataire, PriseId prise) {
        return Optional.ofNullable(prises.get(prise)).filter(trouvee -> trouvee.locataire().equals(locataire));
    }

    @Override
    public synchronized void ajouter(PriseInventaire prise) {
        boolean dejaEnCours = prises.values().stream().anyMatch(autre -> autre.locataire().equals(prise.locataire())
                && autre.entete().site().equals(prise.entete().site()) && autre.etat() == EtatPrise.EN_COURS);
        if (dejaEnCours) {
            throw new PriseDejaEnCours();
        }
        prises.put(prise.id(), prise);
    }

    @Override
    public synchronized void enregistrerLigne(PriseInventaire prise, DenreeId denree) {
        PriseInventaire stockee = prises.get(prise.id());
        Map<DenreeId, LigneComptage> lignes = new LinkedHashMap<>(stockee.lignes());
        lignes.put(denree, prise.ligne(denree).orElseThrow());
        prises.put(prise.id(), new PriseInventaire(stockee.locataire(), stockee.id(), stockee.entete(), stockee.etat(),
                stockee.termineeLe(), lignes));
    }

    @Override
    public synchronized void enregistrerTerminaison(PriseInventaire prise) {
        if (prises.get(prise.id()).etat() == EtatPrise.TERMINEE) {
            throw new PriseTerminee();
        }
        prises.put(prise.id(), prise);
    }
}
