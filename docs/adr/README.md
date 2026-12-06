# Registre des décisions d'architecture (ADR)

Format **MADR** : contexte, options considérées, décision, conséquences. Un ADR accepté n'est jamais réécrit : une décision
qui change produit un nouvel ADR qui **remplace** l'ancien (statut « Remplacé par ADR NNNN »).

**Héritage du socle.** Les ADR numérotés sous 0100 viennent du socle de VinaMedic, dont VinaFoodService est issu le 3 décembre
2026 ([ADR 0100](0100-socle-repris-de-vinamedic.md)). Ils gardent leur numéro d'origine pour la traçabilité ; ceux des modules de
santé non repris ont été retirés et leurs numéros ne sont pas réattribués. Les décisions propres à VinaFoodService commencent à
**0100**.

| N° | Décision | Statut |
|---|---|---|
| [0001](0001-monolithe-modulaire.md) | Monolithe modulaire Java / React, un module par contexte métier | Accepté |
| [0002](0002-ddd-clean-architecture-paquets.md) | DDD + Clean Architecture ; une responsabilité = un paquet | Accepté |
| [0003](0003-cqrs-sans-event-sourcing.md) | CQRS sans event sourcing | Accepté |
| [0004](0004-multi-locataire-base-partagee-rls.md) | Multi-tenant : base partagée, schéma par module, RLS forcée | Accepté |
| [0005](0005-configuration-dynamique-par-catalogues.md) | Aucune référence fonctionnelle figée : catalogues et configurations versionnés par tenant | Accepté |
| [0007](0007-permissions-codees-roles-configurables.md) | Permissions définies par le code, rôles et portées définis par le tenant | Accepté |
| [0008](0008-persistance-jdbc-liquibase.md) | Persistance `JdbcClient` + Liquibase, sans ORM | Accepté |
| [0009](0009-spring-data-jpa-pour-les-nouveaux-adaptateurs.md) | Spring Data JPA (Hibernate 7) pour les nouveaux adaptateurs (entités `…Jpa`, dépôts `…Depot`) | Accepté |
| [0010](0010-images-conteneurs.md) | Images de conteneur : API, client (production / démo), E2E, performance | Accepté |
| [0011](0011-portee-plateforme-et-registre-des-tenants.md) | Portée « plateforme », registre des tenants sous RLS forcée, contrôle du tenant actif | Accepté |
| [0012](0012-unite-de-travail-pour-les-commandes-inter-modules.md) | Unité de travail (port d'application) pour une commande qui écrit dans plusieurs modules | Accepté |
| [0013](0013-journal-de-configuration-par-interception.md) | Journal de configuration : annotation des commandes, aspect transactionnel, chaîne d'empreintes par tenant | Accepté |
| [0014](0014-notifications-par-boite-d-envoi.md) | Notifications courriel : boîte d'envoi préparée dans la transaction de l'événement, expédition planifiée verrouillée, SMTP de l'exploitation | Accepté |
| [0015](0015-purge-par-fonction-de-base-a-liste-blanche.md) | Rétention : purge par fonction `SECURITY DEFINER` à liste blanche, registre des purges en ajout seul | Accepté |
| [0016](0016-export-de-portabilite-par-catalogue.md) | Export de portabilité : lecture générique du catalogue sous la RLS du tenant, identifiants en clair par le module patient | Accepté |
| [0017](0017-destruction-d-un-tenant-par-fonction-de-plateforme.md) | Destruction d'un tenant : fonction de plateforme à double validation, attestation, sauvegardes en rotation bornée | Accepté |
| [0018](0018-connexion-de-demonstration-en-profil-local.md) | Connexion de démonstration en profil local (profils configurés), garde de session côté client | Accepté |
| [0019](0019-modules-activables-par-tenant.md) | Modules activables par tenant : permissions du module retirées à la résolution | Accepté |
| [0020](0020-catalogue-commercial-de-la-plateforme.md) | Catalogue commercial de la plateforme : schéma `plateforme`, offres, licences nommées | Accepté |
| [0021](0021-prefacturation-des-tenants.md) | Préfacturation des tenants : utilisation relevée au calcul, pièce conservée hors des données du tenant | Accepté |
| [0024](0024-modes-d-installation.md) | Deux modes d'installation (SaaS au Québec ou installation dédiée) ; choix ouvert pour le premier client (D-03, Q-07) | Accepté |
| [0026](0026-authentification-par-annuaire-ldap.md) | Authentification par l'annuaire Active Directory via Keycloak fédéré en LDAP (OIDC) | Remplacé en partie par [0045](0045-annuaire-ldaps-direct-et-second-facteur-hors-reseau.md) |
| [0029](0029-aide-contextuelle-contenu-editeur-et-complement-du-tenant.md) | Aide contextuelle : contenu de l'éditeur dans les ressources du client, complément du tenant en configuration | Accepté |
| [0031](0031-archivage-dans-un-schema-dedie.md) | Archivage des données échues dans un schéma dédié, disposition clinique approuvée | Accepté |
| [0036](0036-fournisseur-identite-par-tenant.md) | Fournisseur d'identité OIDC par tenant, tenant déduit de l'émetteur | Accepté |
| [0037](0037-attribution-par-une-autre-personne.md) | Un rôle est attribué par une autre personne, sauf au démarrage du tenant | Accepté |
| [0039](0039-session-locale-signee-par-la-plateforme.md) | Connexion par compte local : session RS256 signée par la plateforme, révoquée par génération ; Argon2id | Accepté |
| [0040](0040-edition-concurrente-verrou-optimiste.md) | Édition concurrente : verrou optimiste versionné, `ETag` / `If-Match`, 428 sans version, 409 nommant l'auteur | Accepté |
| [0044](0044-connexion-locale-nat-duree-absolue-garde-demarrage.md) | Connexion locale derrière le NAT des établissements (quotas, pare-feu), durée absolue de session, garde de démarrage en liste blanche ; complète 0039 | Accepté |
| [0045](0045-annuaire-ldaps-direct-et-second-facteur-hors-reseau.md) | Annuaire Active Directory joint en LDAPS par l'API, rôles par groupe relus à chaque connexion ; second facteur TOTP hors des plages internes ; journal des accès ; remplace en partie 0026 | Accepté |
| [0050](0050-lecture-composee-bornee.md) | Lecture composée bornée : annotation `@LectureComposeeBornee` qui énonce la borne réelle, admise par la règle de pagination ; composants hors des gestionnaires de requête | Accepté |
| [0058](0058-durcissement-annuaire-avant-production.md) | Durcissement de l'annuaire avant production : ressaisies du mot de passe limitées et comptées, démarrage refusé sans mandataires de confiance ni réseau de la plateforme, réseaux d'annuaire hors boucle locale, métadonnées et VPC, écart de temps nommé | Accepté |

**Correspondance avec les normes de l'équipe.** Les [normes de développement](../normes/04-normes-de-developpement.md) sont communes
aux produits Vina et citent des ADR de la plateforme d'origine : « ADR 0025 » (une responsabilité = un paquet) correspond ici à
l'[ADR 0002](0002-ddd-clean-architecture-paquets.md) ; « ADR 0048 » (journalisation) et « ADR 0011 » (journal d'audit) sont
appliqués tels que décrits dans les normes §3.4 et dans l'[architecture logicielle §8](../architecture/02-architecture-logicielle.md#8-journalisation-audit-et-erreurs).
| [0100](0100-socle-repris-de-vinamedic.md) | Socle repris de VinaMedic, modules de santé exclus, numérotation conservée | Accepté |
| [0101](0101-portee-d-organisation-donneur-prestataire-fournisseur.md) | Portée d'organisation : donneur d'ordre, prestataire, fournisseur | Accepté |
| [0102](0102-tablette-hors-ligne-pwa-file-de-synchronisation.md) | Tablette hors ligne : PWA et file de synchronisation idempotente | Accepté |
| [0103](0103-quantites-unites-et-conversions.md) | Quantités, unités et conversions (BigDecimal, conversions par denrée) | Accepté |
| [0104](0104-recommandations-explicables-par-strategies.md) | Recommandations explicables par stratégies paramétrées par le tenant | Accepté |
| [0105](0105-categories-de-conservation-du-socle-alimentaire.md) | Catégories de conservation du socle alimentaire (familles SECURITE, ADMINISTRATIVE, AUDIT) | Accepté |
| [0106](0106-gabarit-de-referentiels-applique-a-l-inscription.md) | Gabarit de référentiels appliqué à l'inscription d'un tenant (ressource versionnée, événement LocataireInscrit) | Accepté |
| [0107](0107-portee-d-organisation-restriction-des-permissions-effectives.md) | Portée d'organisation : restriction des permissions effectives (amende 0101) | Accepté |
| [0108](0108-conversions-par-denree-vers-l-unite-principale.md) | Conversions par denrée vers l'unité principale, facteur propre à chaque article, en attendant les attributs des unités (amende 0103) | Accepté |
| [0110](0110-releve-inter-regions-en-veille-reduite-et-bascule-decidee.md) | Relève inter-régions en veille réduite (ca-west-1), bascule décidée par une personne, racine Terraform de bascule autonome | Accepté |
| [0111](0111-provisionnement-scim-par-tenant-groupes-et-second-facteur-de-l-administration.md) | Provisionnement SCIM 2.0 par tenant (jeton préfixé du tenant, empreinte seule), rôles portés par les groupes provisionnés (attributions `federation`), second facteur exigé pour les permissions `administrer` ; complète 0036, 0045 | Accepté |
| [0112](0112-prix-en-ajout-seul-listes-chargees-et-quarantaine.md) | Prix en ajout seul, listes de prix chargées par fichier CSV contrôlé (module `integration`), liste en erreur rejetée entière, variation en quarantaine, portée en échec fermé | Accepté |
| [0113](0113-versions-de-recette-immuables-allergenes-calcules-mise-a-l-echelle.md) | Versions de recette immuables (un brouillon, une active, garanties en base), allergènes calculés à la lecture, mise à l'échelle par un seul arrondi, photographies derrière un port de stockage (VF-04b) | Accepté |
| [0114](0114-releves-quotidiens-des-licences-en-ajout-seul.md) | Relevés quotidiens des licences en ajout seul (utilisateurs actifs, sites actifs), jour du relevé dans le fuseau du tenant, schéma `locataire` sous RLS du tenant, conservés au-delà de la destruction | Accepté |
| [0115](0115-gabarit-de-recette-substituts-declares-par-composante.md) | Gabarit de recette : au plus 10 substituts déclarés par composante, de la même catégorie, chacun avec sa quantité ; variante lue sans être enregistrée, allergènes recalculés sur le contenu effectif | Accepté |
| [0116](0116-cout-de-revient-calcule-a-la-lecture-prix-du-fournisseur-du-site.md) | Coût de revient calculé à la lecture : offre la moins chère des fournisseurs du site, un seul arrondi, coût partiel jamais compté à 0 $, bornes d'intervalle par type de plat | Accepté |
| [0117](0117-photographies-de-recette-port-de-stockage-reencodage-sans-exif.md) | Photographies de recette : port de stockage (fichiers, objet), type lu dans les octets, dimensions bornées avant décodage, réencodage sans EXIF, lecture authentifiée, au plus 10 par recette | Accepté |
| [0118](0118-valeur-nutritive-de-la-recette-unite-gramme-designee-arrondis-d-etiquetage.md) | Valeur nutritive de la recette : unité « gramme » désignée par le tenant, masse par les conversions de la denrée, somme à la lecture (variante comprise), nutriment partiel jamais compté à 0, arrondis d'étiquetage par stratégie | Accepté |
| [0119](0119-regles-de-composition-strategies-du-logiciel-parametres-du-tenant.md) | Règles de composition des menus : stratégies offertes par le logiciel, paramètres, sévérité et activation du tenant ; familles des mets tenues par le module `menu` | Accepté |
| [0120](0120-cycle-de-menus-versionne-validation-par-une-autre-personne.md) | Cycle de menus versionné (`If-Match`), machine d'états de validation, décision par une autre personne que l'auteur de la soumission, historique des repas en ajout seul | Accepté |
| [0121](0121-cout-previsionnel-par-convive-calcule-a-la-lecture.md) | Coût prévisionnel par convive calculé à la lecture (port publié `cout.CoutsPublies`), parts égales entre les choix d'un repas, coût partiel jamais compté à 0 $ | Accepté |
| [0125](0125-production-et-registres-en-ajout-seul-evenements-pour-l-inventaire.md) | Production par repas et par mets en portions, corrigée sur place ; registres des surplus et des pertes en ajout seul (correction motivée), valeur figée au coût de revient, seuil et conservation du tenant ; événements publiés pour l'inventaire, le menu et les alertes | Accepté |
| [0126](0126-popularite-relative-parts-observees-et-composition-par-popularite.md) | Popularité relative des plats : parts observées par configuration de choix (types de plat offerts ensemble), saison par proximité calendaire, relâchement publié des contingents puis de la saison, calcul à la lecture ; stratégie de composition `popularite-minimale` et popularité prévue dans la grille du cycle | Accepté |
| [0123](0123-journal-des-mouvements-d-inventaire-en-ajout-seul.md) | Journal des mouvements d'inventaire en ajout seul (SELECT et INSERT seulement), natures du MCD, ajustement motivé, écritures d'un site sérialisées par verrou consultatif, point d'entrée idempotent pour les événements des autres modules | Accepté |
| [0124](0124-valorisation-de-l-inventaire-au-cout-moyen-pondere.md) | Valorisation de l'inventaire au coût moyen pondéré perpétuel, derrière une stratégie ; coût et valeur figés sur chaque mouvement | Accepté |
| [0122](0122-commandes-fournisseurs-besoins-a-la-lecture-commande-figee-validation-et-avis.md) | Commandes aux fournisseurs : besoins calculés à la lecture (menus approuvés × présences prévues − stock − en attente), commande figée à la préparation et arrondie à l'unité de commande, validation par une autre personne, bon PDF à la demande, avis au courriel du canal du fournisseur | Accepté |
| [0132](0132-lots-imputations-en-ajout-seul-premier-perime-premier-sorti.md) | Lots de denrées : quantité restante = somme d'imputations en ajout seul, consommation du premier périmé par stratégie sous le verrou du site, aucune valeur propre (coût moyen pondéré), délai d'échéance du tenant | Accepté |
| [0133](0133-registre-de-congelation-date-limite-calculee-durees-du-referentiel.md) | Registre de congélation en ajout seul : date limite calculée, durées de conservation du référentiel (codes ISO 8601), denrée congelée en lot enfant, surplus congelé par le chef et retraits en ajout seul | Accepté |
| [0138](0138-quantites-recommandees-par-mets.md) | Quantités recommandées par mets : présences prévues × part du mets × portions servies par convive, étapes arrondies dont les effets additifs sont publiés, surplus utilisables signalés et déduits au choix du tenant, port inversé des mets du menu, stratégies `consommation-observee` et `parts-prevues` | Accepté |
| [0139](0139-perimetre-de-la-tarification-fournisseur-et-sites.md) | Périmètre de la tarification : fournisseur rattaché porté par les permissions effectives, sites résolus par les contrats non échus ; écritures de la conseillère sur tout le tenant ; amende 0107 et 0112 | Accepté |
| [0130](0130-reception-des-commandes-attestation-et-entree-en-inventaire.md) | Réception des commandes : constats en ajout seul (le dernier fait foi), attestation qui fige, entrée en inventaire par l'événement `ReceptionAttestee`, demande de remboursement des retours, quantité en attente soldée, stock lu par le port commun `StocksInventaire` (pas de cycle entre modules) | Accepté |
| [0131](0131-abonnes-de-l-inventaire-a-la-production-et-aux-pertes.md) | Abonnés de l'inventaire à la production (sortie des ingrédients à l'échelle de la différence de portions) et aux pertes de denrées (correction par annulation de la perte corrigée), idempotents | Accepté |
| [0128](0128-rapports-de-couts-calcules-a-la-lecture-attribution-sequentielle.md) | Rapports de coûts calculés à la lecture (module `pilotage` sans table, bornes), attribution séquentielle des variations (recettes, ingrédients, prix), périodicités du domaine, coût au jour de référence de la période, portée exigeant la lecture des rapports et des coûts, export synchrone CSV et PDF/A | Accepté |
| [0141](0141-tableaux-de-bord-par-profil-indicateurs-strategies-composition-du-tenant.md) | Tableaux de bord par profil : horizons du domaine (terrain, gestionnaire, direction, organisation), huit indicateurs en stratégies dont le tenant choisit la liste et l'ordre, lus par des ports publiés, chacun filtré par ses permissions site par site ; une source en échec rend son seul indicateur indisponible | Accepté |
| [0136](0136-reprise-des-donnees-cibles-publiees-par-les-modules-lots-rejouables.md) | Reprise des données : port publié `CibleReprise` implémenté par chaque module cible, lot validé sans écrire et conservé, application en une transaction sur la version lue, rejouable par clé naturelle, permission administrative sur tout le tenant ; cible inventaire reportée | Accepté |
| [0134](0134-transfert-intersite-en-deux-temps-verrous-et-separation-des-taches.md) | Transfert intersite en deux temps (expédition au coût moyen pondéré de l'émetteur, réception au coût d'expédition et charge interne à la valeur reçue), jamais deux verrous de site par transaction (verrou consultatif avant l'UPDATE conditionnel), approbation au-delà d'un seuil du tenant par une autre personne que l'expéditeur | Accepté |
| [0135](0135-module-finance-charges-internes-et-production-centralisee.md) | Module `finance` : charges internes en ajout seul, production centralisée en portions au coût de revient du jour à l'émetteur (coût partiel refusé), numéros par tenant et par année ; imputation budgétaire (VF-22) ouverte | Accepté |
