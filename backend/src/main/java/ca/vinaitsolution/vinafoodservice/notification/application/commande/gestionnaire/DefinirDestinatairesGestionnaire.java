package ca.vinaitsolution.vinafoodservice.notification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.notification.application.commande.DefinirDestinatairesCommande;
import ca.vinaitsolution.vinafoodservice.notification.domaine.entite.Destinataires;
import ca.vinaitsolution.vinafoodservice.notification.domaine.port.DestinatairesRepository;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.notification.domaine.valeur.TypeNotification;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Désigne les destinataires par type (MT-08 a, règles 1 et 5) : type du code, adresses valides, au plus 20 par type. */
public class DefinirDestinatairesGestionnaire {

    static final String TYPE_INCONNU = "notification.type-inconnu";
    static final String ADRESSE_INVALIDE = "notification.adresse-invalide";
    static final String TROP_NOMBREUX = "notification.destinataires-trop-nombreux";

    private final DestinatairesRepository destinataires;

    public DefinirDestinatairesGestionnaire(DestinatairesRepository destinataires) {
        this.destinataires = destinataires;
    }

    @ModificationConfiguration(domaine = "notification.destinataires.definir")
    public void traiter(DefinirDestinatairesCommande commande) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        commande.destinataires().forEach((nom, adresses) -> erreur(nom, adresses).ifPresent(erreurs::add));
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs.stream().sorted((a, b) -> a.champ().compareTo(b.champ())).toList());
        }
        Map<TypeNotification, Set<AdresseCourriel>> parType = commande.destinataires().entrySet().stream()
                .filter(entree -> !entree.getValue().isEmpty())
                .collect(Collectors.toMap(entree -> TypeNotification.designable(entree.getKey()).orElseThrow(), entree -> entree.getValue().stream()
                        .map(String::strip).map(AdresseCourriel::new).collect(Collectors.toSet())));
        destinataires.enregistrer(new Destinataires(commande.locataire(), parType));
    }

    private static Optional<ErreurChamp> erreur(String nom, List<String> adresses) {
        String champ = "destinataires." + nom;
        if (TypeNotification.designable(nom).isEmpty()) {
            return Optional.of(new ErreurChamp(champ, TYPE_INCONNU));
        }
        if (adresses.stream().map(String::strip).distinct().count() > Destinataires.MAXIMUM) {
            return Optional.of(new ErreurChamp(champ, TROP_NOMBREUX));
        }
        return adresses.stream().map(String::strip).allMatch(AdresseCourriel::estValide) ? Optional.empty()
                : Optional.of(new ErreurChamp(champ, ADRESSE_INVALIDE));
    }
}
