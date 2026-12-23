package ca.vinaitsolution.vinafoodservice.incident.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.EvenementSecuriteVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.FacteursVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RapportVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RubriquesVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.NatureEvenement;

import java.time.Instant;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Registre en mémoire, même contrat que l'adaptateur JPA (copies : une modification non enregistrée ne se voit pas). */
public final class EvenementSecuriteMemoire implements EvenementSecuriteRepository, EvenementSecuriteLecture {

    private final Map<EvenementSecuriteId, EvenementSecurite> evenements = new LinkedHashMap<>();

    @Override
    public void ajouter(EvenementSecurite evenement) {
        evenements.put(evenement.origine().id(), copie(evenement));
    }

    @Override
    public Optional<EvenementSecurite> charger(LocataireId locataire, EvenementSecuriteId id) {
        return Optional.ofNullable(evenements.get(id)).filter(e -> e.origine().locataire().equals(locataire)).map(EvenementSecuriteMemoire::copie);
    }

    @Override
    public void mettreAJour(EvenementSecurite evenement) {
        evenements.put(evenement.origine().id(), copie(evenement));
    }

    @Override
    public boolean existeOuvertPour(LocataireId locataire, String acteur, NatureEvenement nature, Instant depuis) {
        return evenements.values().stream().anyMatch(e -> e.origine().locataire().equals(locataire) && e.origine().acteurEnCause().equals(acteur)
                && e.origine().nature() == nature && e.cloture().isEmpty() && !e.origine().signaleLe().isBefore(depuis));
    }

    @Override
    public Page<EvenementSecuriteVue> lister(LocataireId locataire, Pagination pagination) {
        List<EvenementSecuriteVue> du = evenements.values().stream().filter(e -> e.origine().locataire().equals(locataire))
                .sorted(Comparator.comparing((EvenementSecurite e) -> e.origine().signaleLe()).reversed()).map(EvenementSecuriteMemoire::vue).toList();
        return new Page<>(du.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(), pagination.taille(),
                du.size());
    }

    @Override
    public Optional<EvenementSecuriteVue> lire(LocataireId locataire, String evenement) {
        return charger(locataire, new EvenementSecuriteId(UUID.fromString(evenement))).map(EvenementSecuriteMemoire::vue);
    }

    private static EvenementSecurite copie(EvenementSecurite e) {
        return new EvenementSecurite(e.origine(), e.rubriques(), e.cloture());
    }

    private static EvenementSecuriteVue vue(EvenementSecurite e) {
        var r = e.rubriques();
        return new EvenementSecuriteVue(e.origine().id().valeur(), e.origine().nature().name(), e.origine().acteurEnCause(), e.origine().signaleLe(),
                e.statut().name(), e.origine().facteurs().map(f -> new FacteursVue(f.nombre(), f.regle().seuil(), f.regle().fenetre().toMinutes())),
                new RubriquesVue(r.renseignementsVises(), r.circonstances(), r.periode().debut(), r.periode().fin(),
                r.priseConnaissance(), r.personnes().concernees(), r.personnes().auQuebec(), r.mesures()),
                e.cloture().map(c -> new RapportVue(c.rapport().causes(), c.rapport().actions(), c.rapport().mesuresPreventives())),
                e.cloture().map(EvenementSecurite.Cloture::closLe));
    }
}
