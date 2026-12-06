package ca.vinaitsolution.vinafoodservice.notification.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.notification.application.requete.LireDestinatairesRequete;
import ca.vinaitsolution.vinafoodservice.notification.application.vue.DestinatairesVue;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Destinataires;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.DestinatairesRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;

import java.util.Arrays;
import java.util.Optional;
import java.util.stream.Collectors;

/** Destinataires désignés par type et types proposés (MT-08 a, règle 1). */
public class LireDestinatairesGestionnaire {

    private final DestinatairesRepository destinataires;

    public LireDestinatairesGestionnaire(DestinatairesRepository destinataires) {
        this.destinataires = destinataires;
    }

    public Optional<DestinatairesVue> traiter(LireDestinatairesRequete requete) {
        Destinataires designes = destinataires.charger(requete.locataire());
        return Optional.of(new DestinatairesVue(designes.parType().entrySet().stream().collect(Collectors.toMap(entree -> entree.getKey().name(),
                entree -> entree.getValue().stream().map(AdresseCourriel::valeur).sorted().toList())),
                Arrays.stream(TypeNotification.values()).filter(TypeNotification::estDesignable).map(Enum::name).toList()));
    }
}
