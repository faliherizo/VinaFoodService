package ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.ExpedierNotificationsCommande;
import ca.vinaitsolution.vinafoodservice.notification.application.port.ExpediteurCourriel;
import ca.vinaitsolution.vinafoodservice.notification.application.port.RedactionNotification;
import ca.vinaitsolution.vinafoodservice.notification.application.port.SuiviAvisAdresses;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.AvisEnEchecVue;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Notification;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.NotificationRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.LangueCourriel;

import java.util.List;

/**
 * Expédie un lot de notifications en attente du tenant (MT-08 a, règles 3 et 4) : rédigées sans renseignement de santé ; échec
 * passager retenté au plus 3 fois ; canal non configuré : échec motivé, sans nouvelle tentative. L'échec définitif d'un avis référencé
 * est signalé au module de l'objet annoncé (VF-92).
 */
public class ExpedierNotificationsGestionnaire {

    public static final int LOT = 50;
    static final String ECHEC_PASSAGER = "echec-passager";
    static final String CANAL_NON_CONFIGURE = "canal-non-configure";

    private final NotificationRepository notifications;
    private final RedactionNotification redaction;
    private final ExpediteurCourriel expediteur;
    private final Horloge horloge;
    private final SuiviAvisAdresses suivi;

    /** Horloge et suivi des avis référencés (VF-92). */
    public record Services(Horloge horloge, SuiviAvisAdresses suivi) {
    }

    public ExpedierNotificationsGestionnaire(NotificationRepository notifications, RedactionNotification redaction, ExpediteurCourriel expediteur,
                                             Horloge horloge) {
        this(notifications, redaction, expediteur, new Services(horloge, SuiviAvisAdresses.AUCUN));
    }

    public ExpedierNotificationsGestionnaire(NotificationRepository notifications, RedactionNotification redaction, ExpediteurCourriel expediteur,
                                             Services services) {
        this.notifications = notifications;
        this.redaction = redaction;
        this.expediteur = expediteur;
        this.horloge = services.horloge();
        this.suivi = services.suivi();
    }

    public int traiter(ExpedierNotificationsCommande commande) {
        List<Notification> lot = notifications.enAttente(commande.locataire(), LOT);
        lot.forEach(this::expedier);
        return lot.size();
    }

    private void expedier(Notification notification) {
        Notification.Identite identite = notification.identite();
        // Expression switch exhaustive : un résultat ajouté au port ne compile plus tant qu'il n'est pas consigné ici.
        Runnable consignation = switch (expediteur.expedier(redaction.rediger(identite.type().name(), identite.type().chemin(),
                identite.destinataire().valeur(), notification.langue().map(LangueCourriel::etiquette)))) {
            case ENVOYE -> () -> notification.envoyee(horloge.maintenant());
            case ECHEC_PASSAGER -> () -> notification.echouee(ECHEC_PASSAGER, horloge.maintenant());
            case CANAL_NON_CONFIGURE -> () -> notification.abandonnee(CANAL_NON_CONFIGURE, horloge.maintenant());
        };
        consignation.run();
        notifications.mettreAJour(notification);
        if (notification.estEnEchec()) {
            notification.reference().ifPresent(objet -> suivi.echec(identite.locataire(), new AvisEnEchecVue(identite.type().name(),
                    objet.objet(), objet.rang(), notification.suivi().traitee().orElseGet(horloge::maintenant))));
        }
    }
}
