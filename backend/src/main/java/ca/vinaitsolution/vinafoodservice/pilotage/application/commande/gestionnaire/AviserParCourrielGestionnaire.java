package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CourrielsNominatifs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.AviserParCourrielCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.CanalCourrielAvis;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.evenement.CourrielsAvisDemandes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.CanauxCourrielAvisRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PlafondCourrielsAvis;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Résumé par courriel des avis d'un passage (VF-59, ADR 0186) : au plus un courriel par personne et par passage, aux seules
 * personnes qui ont consenti, dont le compte a une adresse nominative, sous le plafond quotidien du tenant. Les envois réservés et
 * les courriels demandés à la boîte d'envoi le sont dans la même transaction.
 */
public class AviserParCourrielGestionnaire {

    private final CanauxCourrielAvisRepository canaux;
    private final CourrielsNominatifs courriels;
    private final Horloge horloge;
    private final PublicateurEvenements publicateur;

    public AviserParCourrielGestionnaire(CanauxCourrielAvisRepository canaux, CourrielsNominatifs courriels, Horloge horloge,
                                         PublicateurEvenements publicateur) {
        this.canaux = Objects.requireNonNull(canaux, "canaux");
        this.courriels = Objects.requireNonNull(courriels, "courriels");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
        this.publicateur = Objects.requireNonNull(publicateur, "publicateur");
    }

    /** @return le nombre de courriels demandés */
    public int traiter(AviserParCourrielCommande commande) {
        if (commande.destinataires().isEmpty()) {
            return 0;
        }
        List<CanalCourrielAvis> consentis = canaux.consentisPourEnvoi(commande.locataire(), commande.destinataires());
        if (consentis.isEmpty()) {
            return 0;
        }
        Set<String> sujets = consentis.stream().map(CanalCourrielAvis::destinataire).collect(Collectors.toSet());
        Map<String, String> adresses = courriels.courriels(commande.locataire(), sujets);
        PlafondCourrielsAvis plafond = canaux.plafond(commande.locataire());
        Instant le = horloge.maintenant();
        List<CourrielsAvisDemandes.Envoi> envois = new ArrayList<>();
        consentis.stream().filter(canal -> adresses.containsKey(canal.destinataire())).forEach(canal ->
                canal.reserverEnvoi(le, plafond).ifPresent(langue -> {
                    canaux.enregistrer(canal);
                    envois.add(new CourrielsAvisDemandes.Envoi(adresses.get(canal.destinataire()), langue.etiquette()));
                }));
        if (!envois.isEmpty()) {
            publicateur.publier(new CourrielsAvisDemandes(commande.locataire(), envois));
        }
        return envois.size();
    }
}
