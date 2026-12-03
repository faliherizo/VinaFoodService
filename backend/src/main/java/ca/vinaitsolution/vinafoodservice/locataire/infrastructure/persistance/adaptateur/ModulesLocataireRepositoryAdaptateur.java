package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteePlateforme;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ModulesLocataireLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ModulesLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ModulesLocataireRepository;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.CodeModule;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur.OffreId;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.mappeur.ListeModulesMappeur;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.sql.LocataireSql;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Accès fonctionnel dans le registre des tenants (colonnes {@code modules_inactifs} et {@code offre_id}), en portée plateforme
 * (ADR 0011, ADR 0019, ADR 0020).
 */
@Repository
public class ModulesLocataireRepositoryAdaptateur implements ModulesLocataireRepository, ModulesLocataireLecture {

    private final JdbcClient jdbc;
    private final PorteePlateforme portee;

    public ModulesLocataireRepositoryAdaptateur(JdbcClient jdbc, PorteePlateforme portee) {
        this.jdbc = jdbc;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ModulesLocataire> charger(LocataireId locataire) {
        portee.appliquer();
        return jdbc.sql(LocataireSql.ACCES_FONCTIONNEL).param("id", locataire.valeur())
                .query((ligne, rang) -> acces(locataire, ligne)).optional();
    }

    private static ModulesLocataire acces(LocataireId locataire, ResultSet ligne) throws SQLException {
        Set<CodeModule> inactifs = ListeModulesMappeur.codes(ligne.getString("inactifs")).stream().map(CodeModule::new)
                .collect(Collectors.toSet());
        return new ModulesLocataire(locataire, inactifs, Optional.ofNullable(ligne.getString("offre")).map(UUID::fromString).map(OffreId::new));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Set<String>> inactifs(LocataireId locataire) {
        portee.appliquer();
        return jdbc.sql(LocataireSql.MODULES_INACTIFS).param("id", locataire.valeur()).query(String.class).optional()
                .map(ListeModulesMappeur::codes);
    }

    @Override
    @Transactional
    public void enregistrer(ModulesLocataire modules) {
        portee.appliquer();
        jdbc.sql(LocataireSql.ENREGISTRER_MODULES_INACTIFS).param("id", modules.locataire().valeur())
                .param("inactifs", ListeModulesMappeur.liste(modules.inactifs().stream().map(CodeModule::valeur).toList()))
                .param("offre", modules.offre().map(offre -> offre.valeur().toString()).orElse(null))
                .update();
    }
}
