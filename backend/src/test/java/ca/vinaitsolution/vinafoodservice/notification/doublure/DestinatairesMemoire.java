package ca.vinaitsolution.vinafoodservice.notification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Destinataires;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.DestinatairesRepository;

import java.util.HashMap;
import java.util.Map;

/** Destinataires en mémoire, même contrat que l'adaptateur JPA. */
public final class DestinatairesMemoire implements DestinatairesRepository {

    private final Map<LocataireId, Destinataires> parTenant = new HashMap<>();

    @Override
    public Destinataires charger(LocataireId locataire) {
        return parTenant.getOrDefault(locataire, Destinataires.aucun(locataire));
    }

    @Override
    public void enregistrer(Destinataires destinataires) {
        parTenant.put(destinataires.locataire(), destinataires);
    }
}
