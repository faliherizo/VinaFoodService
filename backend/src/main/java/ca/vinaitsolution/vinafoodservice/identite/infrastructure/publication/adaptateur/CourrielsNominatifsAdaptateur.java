package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CourrielsNominatifs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.UtilisateurDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.CourrielSujetEnregistrement;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Adresses nominatives des comptes actifs (VF-59), dans la portée du tenant : l'adresse du compte local, la seule que
 * l'identité conserve (un compte fédéré n'en a pas, ADR 0036).
 */
@Component
public class CourrielsNominatifsAdaptateur implements CourrielsNominatifs {

    private final UtilisateurDepot utilisateurs;
    private final PorteeLocataire portee;

    public CourrielsNominatifsAdaptateur(UtilisateurDepot utilisateurs, PorteeLocataire portee) {
        this.utilisateurs = utilisateurs;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> courriel(LocataireId locataire, Acteur acteur) {
        return Optional.ofNullable(courriels(locataire, Set.of(acteur.sujet())).get(acteur.sujet()));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, String> courriels(LocataireId locataire, Set<String> sujets) {
        if (sujets.size() > SUJETS_MAX) {
            throw new IllegalArgumentException("au plus " + SUJETS_MAX + " sujets par lecture : " + sujets.size());
        }
        if (sujets.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return utilisateurs.courriels(locataire.valeur(), sujets).stream()
                .collect(Collectors.toUnmodifiableMap(CourrielSujetEnregistrement::sujet, CourrielSujetEnregistrement::courriel));
    }
}
