package ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.incident.application.port.EvenementSecuriteLecture;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.EvenementSecuriteVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.FacteursVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RapportVue;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RubriquesVue;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.EvenementSecurite;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.EvenementSecuriteRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.EvenementSecuriteId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.FacteursDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.NatureEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RapportPostEvenement;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.RegleDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.Rubriques;
import ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.depot.EvenementSecuriteDepot;
import ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.jpa.EvenementSecuriteJpa;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Événements de sécurité sur Spring Data JPA (ADR 0009) : rubriques et rapport en JSON, tenant appliqué (RLS). */
@Repository
public class EvenementSecuriteRepositoryAdaptateur implements EvenementSecuriteRepository, EvenementSecuriteLecture {

    private final EvenementSecuriteDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final JsonMapper json;

    public EvenementSecuriteRepositoryAdaptateur(EvenementSecuriteDepot depot, EntityManager entites, PorteeLocataire portee, JsonMapper json) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
        this.json = json;
    }

    @Override
    @Transactional
    public void ajouter(EvenementSecurite evenement) {
        portee.appliquer(evenement.origine().locataire());
        entites.persist(jpa(evenement));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EvenementSecurite> charger(LocataireId locataire, EvenementSecuriteId id) {
        portee.appliquer(locataire);
        return depot.findById(new EvenementSecuriteJpa.Cle(locataire.valeur(), id.valeur())).map(this::domaine);
    }

    @Override
    @Transactional
    public void mettreAJour(EvenementSecurite evenement) {
        portee.appliquer(evenement.origine().locataire());
        entites.merge(jpa(evenement));
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeOuvertPour(LocataireId locataire, String acteur, NatureEvenement nature, Instant depuis) {
        portee.appliquer(locataire);
        return depot.existeOuvert(locataire.valeur(), acteur, nature.name(), depuis);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<EvenementSecuriteVue> lister(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<EvenementSecuriteJpa> page = depot.recents(locataire.valeur(),
                PageRequest.of(pagination.page() - 1, pagination.taille()));
        return new Page<>(page.getContent().stream().map(this::vue).toList(), pagination.page(), pagination.taille(), page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<EvenementSecuriteVue> lire(LocataireId locataire, String evenement) {
        portee.appliquer(locataire);
        return depot.findById(new EvenementSecuriteJpa.Cle(locataire.valeur(), UUID.fromString(evenement))).map(this::vue);
    }

    private EvenementSecuriteJpa jpa(EvenementSecurite evenement) {
        EvenementSecurite.Origine origine = evenement.origine();
        Optional<EvenementSecurite.Cloture> cloture = evenement.cloture();
        return new EvenementSecuriteJpa(new EvenementSecuriteJpa.Cle(origine.locataire().valeur(), origine.id().valeur()),
                new EvenementSecuriteJpa.Origine(origine.nature().name(), origine.acteurEnCause(), origine.signaleLe()),
                origine.facteurs().map(f -> new EvenementSecuriteJpa.Facteurs(f.nombre(), f.regle().seuil(), (int) f.regle().fenetre().toMinutes()))
                        .orElse(EvenementSecuriteJpa.Facteurs.AUCUN),
                new EvenementSecuriteJpa.Contenu(json.writeValueAsString(rubriques(evenement.rubriques())),
                        cloture.map(c -> json.writeValueAsString(rapport(c.rapport()))).orElse(null), cloture.map(EvenementSecurite.Cloture::closLe)
                        .orElse(null)));
    }

    private EvenementSecurite domaine(EvenementSecuriteJpa jpa) {
        EvenementSecuriteJpa.Cle cle = jpa.cle();
        EvenementSecuriteJpa.Origine origine = jpa.origine();
        EvenementSecuriteJpa.Contenu contenu = jpa.contenu();
        RubriquesVue r = json.readValue(contenu.rubriques(), RubriquesVue.class);
        Optional<EvenementSecurite.Cloture> cloture = Optional.ofNullable(contenu.rapport()).map(texte -> json.readValue(texte, RapportVue.class))
                .map(rapport -> new EvenementSecurite.Cloture(new RapportPostEvenement(rapport.causes(), rapport.actions(),
                        rapport.mesuresPreventives()), contenu.closLe()));
        return new EvenementSecurite(new EvenementSecurite.Origine(new EvenementSecuriteId(cle.id()), new LocataireId(cle.locataireId()),
                NatureEvenement.valueOf(origine.nature()), origine.acteurEnCause(), origine.signaleLe(), facteurs(jpa.facteurs())), new Rubriques(r.renseignementsVises(),
                r.circonstances(), new Rubriques.Periode(r.periodeDebut(), r.periodeFin()), r.priseConnaissance(),
                new Rubriques.Personnes(r.personnesConcernees(), r.personnesAuQuebec()), r.mesures()), cloture);
    }

    private EvenementSecuriteVue vue(EvenementSecuriteJpa jpa) {
        EvenementSecuriteJpa.Origine origine = jpa.origine();
        EvenementSecuriteJpa.Contenu contenu = jpa.contenu();
        String statut = contenu.closLe() == null ? "OUVERT" : "CLOS";
        return new EvenementSecuriteVue(jpa.cle().id(), origine.nature(), origine.acteurEnCause(), origine.signaleLe(), statut,
                facteurs(jpa.facteurs()).map(f -> new FacteursVue(f.nombre(), f.regle().seuil(), f.regle().fenetre().toMinutes())),
                json.readValue(contenu.rubriques(), RubriquesVue.class), Optional.ofNullable(contenu.rapport())
                .map(texte -> json.readValue(texte, RapportVue.class)), Optional.ofNullable(contenu.closLe()));
    }

    /** Facteurs lus : absents si la ligne n'en porte pas (la base garantit qu'ils sont tous présents ou tous nuls). */
    private static Optional<FacteursDetection> facteurs(EvenementSecuriteJpa.Facteurs facteurs) {
        return Optional.ofNullable(facteurs.nombre()).map(nombre -> new FacteursDetection(nombre, new RegleDetection(facteurs.seuil(),
                Duration.ofMinutes(facteurs.fenetreMinutes()))));
    }

    private static RubriquesVue rubriques(Rubriques rubriques) {
        return new RubriquesVue(rubriques.renseignementsVises(), rubriques.circonstances(), rubriques.periode().debut(), rubriques.periode().fin(),
                rubriques.priseConnaissance(), rubriques.personnes().concernees(), rubriques.personnes().auQuebec(), rubriques.mesures());
    }

    private static RapportVue rapport(RapportPostEvenement rapport) {
        return new RapportVue(rapport.causes(), rapport.actions(), rapport.mesuresPreventives());
    }
}
