--liquibase formatted sql

-- Jeu « volume » qui dépend de tables créées après identite/volume.sql (connexion locale, annuaire et second facteur,
-- provisionnement SCIM) : inclus en dernier par identite.changelog.yaml. Ces changesets se trouvaient dans volume.sql et
-- échouaient sur une base vierge (« relation identite.parametres_connexion_locale does not exist »).

--changeset vinafood:identite:volume-vm13b-signature context:volume
-- VM-13b : tirer la signature des notes (plan JMeter vm13). Pour les tenants FICTIFS de mesure : connexion locale active, compte
-- local de « developpeur-local » (sujet des jetons de mesure) au mot de passe DE DÉMONSTRATION public et documenté
-- (Demo-VinaFoodService-2026!, docs/connexion-demonstration.md ; même empreinte Argon2id que le contexte demo), réseaux internes de la
-- machine de tir (boucle locale, réseau des conteneurs) pour que la ressaisie ne demande pas de second facteur, et permission de
-- signer. Contexte volume seulement : jamais chargé hors du profil perf ; aucune donnée client.
INSERT INTO identite.parametres_connexion_locale (locataire_id, est_active, essais_maximum, verrouillage_minutes,
                                                  validite_lien_minutes, longueur_minimale)
SELECT t.id::uuid, true, 10, 15, 15, 8
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
ON CONFLICT (locataire_id) DO NOTHING;
INSERT INTO identite.compte_local (locataire_id, utilisateur_id, courriel, empreinte_mot_de_passe)
SELECT t.id::uuid, md5(t.id || 'developpeur-local')::uuid, 'developpeur-local@volume.vinafood.invalid',
       '$argon2id$v=19$m=19456,t=2,p=1$fTUPYRmzVxCtVe++oj/iLw$HBi2NQEi3nMF/zCXiO2ojzNVzbVdrOAPLBHzYaKJzyY'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
ON CONFLICT (locataire_id, utilisateur_id) DO NOTHING;
INSERT INTO identite.plage_reseau_interne (locataire_id, id, plage, libelle)
SELECT t.id::uuid, md5(t.id || 'reseau-tir-' || r.plage)::uuid, r.plage, r.libelle
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id)
CROSS JOIN (VALUES ('127.0.0.0/8', 'Machine de tir (fictif)'), ('172.16.0.0/12', 'Conteneurs de tir (fictif)')) AS r(plage, libelle)
ON CONFLICT (locataire_id, plage) DO NOTHING;
INSERT INTO identite.permission_role (locataire_id, role_id, permission)
SELECT t.id::uuid, md5(t.id || 'role-administrateur')::uuid, 'intervention.note.signer'
FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id);
--rollback DELETE FROM identite.permission_role WHERE permission = 'intervention.note.signer' AND role_id IN (SELECT md5(t.id || 'role-administrateur')::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id));
--rollback DELETE FROM identite.plage_reseau_interne WHERE id IN (SELECT md5(t.id || 'reseau-tir-' || r.plage)::uuid FROM (VALUES ('0f3c2b1a-0000-4000-8000-0000000001f0'), ('0f3c2b1a-0000-4000-8000-0000000001f1'), ('0f3c2b1a-0000-4000-8000-0000000001f2')) AS t(id) CROSS JOIN (VALUES ('127.0.0.0/8'), ('172.16.0.0/12')) AS r(plage));
--rollback DELETE FROM identite.compte_local WHERE courriel = 'developpeur-local@volume.vinafood.invalid';

--changeset vinafood:identite:volume-vf26-comptes-provisionnes context:volume
-- VF-26 (plan JMeter vf26) : 10 000 comptes provisionnés FICTIFS du tenant de mesure, membres du PATCH d'un groupe au volume maximal.
-- Sujet opaque (l'identifiant du compte, ADR 0111) ; inactifs, pour ne consommer aucune licence. Contexte volume seulement.
INSERT INTO identite.utilisateur (locataire_id, id, sujet, nom_affiche, est_actif)
SELECT '0f3c2b1a-0000-4000-8000-0000000001f0'::uuid, md5('0f3c2b1a-0000-4000-8000-0000000001f0' || 'scim-compte' || n)::uuid, md5('0f3c2b1a-0000-4000-8000-0000000001f0' || 'scim-compte' || n)::uuid::text,
       'Compte SCIM de mesure ' || n, false
FROM generate_series(1, 10000) AS n;
INSERT INTO identite.compte_provisionne (locataire_id, utilisateur_id, nom_utilisateur, identifiant_externe)
SELECT '0f3c2b1a-0000-4000-8000-0000000001f0'::uuid, md5('0f3c2b1a-0000-4000-8000-0000000001f0' || 'scim-compte' || n)::uuid, 'perf-scim-' || lpad(n::text, 5, '0'), 'oid-perf-scim-' || n
FROM generate_series(1, 10000) AS n;
--rollback DELETE FROM identite.membre_groupe_provisionne WHERE locataire_id = '0f3c2b1a-0000-4000-8000-0000000001f0' AND utilisateur_id IN (SELECT md5('0f3c2b1a-0000-4000-8000-0000000001f0' || 'scim-compte' || n)::uuid FROM generate_series(1, 10000) AS n);
--rollback DELETE FROM identite.compte_provisionne WHERE locataire_id = '0f3c2b1a-0000-4000-8000-0000000001f0' AND nom_utilisateur LIKE 'perf-scim-%';
--rollback DELETE FROM identite.utilisateur WHERE locataire_id = '0f3c2b1a-0000-4000-8000-0000000001f0' AND nom_affiche LIKE 'Compte SCIM de mesure %';
