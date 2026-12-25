package ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.notification.application.port.NotificationLecture;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.NotificationVue;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.NotificationRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.LangueCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.NotificationId;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.StatutNotification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.depot.NotificationDepot;
import ca.vinaitsolution.vinafoodservice.notification.infrastructure.persistance.jpa.NotificationJpa;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Boîte d'envoi sur Spring Data JPA (ADR 0009) : ajout, lot en attente verrouillé, mise à jour, lecture paginée ; tenant appliqué (RLS). */
@Repository
public class NotificationRepositoryAdaptateur implements NotificationRepository, NotificationLecture {

    private final NotificationDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public NotificationRepositoryAdaptateur(NotificationDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Notification notification) {
        portee.appliquer(notification.identite().locataire());
        entites.persist(jpa(notification));
    }

    @Override
    @Transactional
    public List<Notification> enAttente(LocataireId locataire, int limite) {
        portee.appliquer(locataire);
        return depot.enAttente(locataire.valeur(), Limit.of(limite)).stream().map(NotificationRepositoryAdaptateur::domaine).toList();
    }

    @Override
    @Transactional
    public void mettreAJour(Notification notification) {
        portee.appliquer(notification.identite().locataire());
        entites.merge(jpa(notification));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationVue> lister(LocataireId locataire, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<NotificationJpa> page = depot.recentes(locataire.valeur(),
                PageRequest.of(pagination.page() - 1, pagination.taille()));
        return new Page<>(page.getContent().stream().map(NotificationRepositoryAdaptateur::vue).toList(), pagination.page(), pagination.taille(),
                page.getTotalElements());
    }

    private static NotificationJpa jpa(Notification notification) {
        Notification.Identite identite = notification.identite();
        Notification.Suivi suivi = notification.suivi();
        return new NotificationJpa(identite.id().valeur(), new NotificationJpa.Entete(identite.locataire().valeur(), identite.type().name(),
                identite.destinataire().valeur()), identite.preparee(), new NotificationJpa.Suivi(suivi.statut().name(), suivi.tentatives(),
                suivi.motif().orElse(null), suivi.traitee().orElse(null))).enLangue(notification.langue().map(LangueCourriel::etiquette)
                .orElse(null)).referencee(notification.reference().orElse(null));
    }

    private static Notification domaine(NotificationJpa jpa) {
        NotificationJpa.Suivi suivi = jpa.suivi();
        return new Notification(new Notification.Identite(new NotificationId(jpa.id()), new LocataireId(jpa.locataireId()),
                TypeNotification.valueOf(jpa.type()), new AdresseCourriel(jpa.destinataire()), jpa.preparee()),
                new Notification.Suivi(StatutNotification.valueOf(suivi.statut()), suivi.tentatives(), Optional.ofNullable(suivi.motif()),
                        Optional.ofNullable(suivi.traitee())), Optional.ofNullable(jpa.langue()).flatMap(LangueCourriel::parEtiquette),
                Optional.ofNullable(jpa.referenceId()));
    }

    private static NotificationVue vue(NotificationJpa jpa) {
        NotificationJpa.Suivi suivi = jpa.suivi();
        return new NotificationVue(jpa.id(), jpa.type(), jpa.destinataire(), suivi.statut(), suivi.tentatives(), Optional.ofNullable(suivi.motif()),
                jpa.preparee());
    }
}
