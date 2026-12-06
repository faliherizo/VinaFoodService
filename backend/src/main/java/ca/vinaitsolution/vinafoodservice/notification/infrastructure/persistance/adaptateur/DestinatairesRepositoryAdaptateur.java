package ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Destinataires;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.DestinatairesRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.depot.DestinatairesDepot;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.jpa.DestinatairesJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Destinataires sur Spring Data JPA (ADR 0009) : ligne créée sans conflit puis remplacée. Un type retiré du code est ignoré à la
 * lecture.
 */
@Repository
public class DestinatairesRepositoryAdaptateur implements DestinatairesRepository {

    private static final TypeReference<Map<String, List<String>>> PAR_TYPE = new TypeReference<>() {
    };

    private final DestinatairesDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final JsonMapper json;

    public DestinatairesRepositoryAdaptateur(DestinatairesDepot depot, EntityManager entites, PorteeLocataire portee, JsonMapper json) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.json = json;
    }

    @Override
    @Transactional(readOnly = true)
    public Destinataires charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findById(locataire.valeur()).map(jpa -> new Destinataires(locataire, json.readValue(jpa.parType(), PAR_TYPE).entrySet()
                .stream().filter(entree -> TypeNotification.designable(entree.getKey()).isPresent())
                .collect(Collectors.toMap(entree -> TypeNotification.valueOf(entree.getKey()), entree -> adresses(entree.getValue())))))
                .orElseGet(() -> Destinataires.aucun(locataire));
    }

    @Override
    @Transactional
    public void enregistrer(Destinataires destinataires) {
        portee.appliquer(destinataires.locataire());
        depot.initialiser(destinataires.locataire().valeur());
        Map<String, List<String>> parType = new TreeMap<>();
        destinataires.parType().forEach((type, adresses) -> parType.put(type.name(), adresses.stream().map(AdresseCourriel::valeur).sorted().toList()));
        entites.merge(new DestinatairesJpa(destinataires.locataire().valeur(), json.writeValueAsString(parType)));
    }

    private static Set<AdresseCourriel> adresses(List<String> valeurs) {
        return valeurs.stream().map(AdresseCourriel::new).collect(Collectors.toSet());
    }
}
