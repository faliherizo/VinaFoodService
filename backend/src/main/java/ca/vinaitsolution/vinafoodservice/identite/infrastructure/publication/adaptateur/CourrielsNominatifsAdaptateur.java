package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.CourrielsNominatifs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Adresses nominatives des comptes actifs (VF-59), en SQL dans la portée du tenant : l'adresse du compte local, la seule que
 * l'identité conserve (un compte fédéré n'en a pas, ADR 0036).
 */
@Component
public class CourrielsNominatifsAdaptateur implements CourrielsNominatifs {

    static final String COURRIELS = """
            SELECT u.sujet, c.courriel FROM identite.utilisateur u
            JOIN identite.compte_local c ON c.locataire_id = u.locataire_id AND c.utilisateur_id = u.id
            WHERE u.locataire_id = :locataire AND u.est_actif AND u.sujet IN (:sujets)""";

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public CourrielsNominatifsAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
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
        Map<String, String> adresses = new HashMap<>();
        jdbc.sql(COURRIELS).param("locataire", locataire.valeur()).param("sujets", sujets)
                .query((ligne, rang) -> Map.entry(ligne.getString("sujet"), ligne.getString("courriel"))).list()
                .forEach(adresse -> adresses.put(adresse.getKey(), adresse.getValue()));
        return Map.copyOf(adresses);
    }
}
