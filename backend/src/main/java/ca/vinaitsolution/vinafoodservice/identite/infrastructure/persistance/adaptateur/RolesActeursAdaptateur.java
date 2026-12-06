package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.sql.RolesActeursSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Noms des rôles des personnes du tenant, publiés aux autres modules pour réduire un auteur à son rôle (EF-62, EF-63). */
@Component
public class RolesActeursAdaptateur implements RolesActeurs {

    private final JdbcClient jdbc;
    private final PorteeLocataire portee;

    public RolesActeursAdaptateur(JdbcClient jdbc, PorteeLocataire portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Acteur, List<String>> roles(LocataireId locataire, Set<Acteur> acteurs) {
        if (acteurs.size() > ACTEURS_MAX) {
            throw new IllegalArgumentException("au plus " + ACTEURS_MAX + " personnes par lecture : " + acteurs.size());
        }
        if (acteurs.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<Acteur, List<String>> roles = new LinkedHashMap<>();
        jdbc.sql(RolesActeursSql.ROLES).param("locataire", locataire.valeur())
                .param("sujets", acteurs.stream().map(Acteur::sujet).toList())
                .query((ligne, rang) -> Map.entry(new Acteur(ligne.getString("sujet")), ligne.getString("nom"))).list()
                .forEach(role -> roles.computeIfAbsent(role.getKey(), cle -> new ArrayList<>()).add(role.getValue()));
        roles.replaceAll((acteur, noms) -> List.copyOf(noms));
        return Map.copyOf(roles);
    }
}
