# Reprise de session — VinaFoodService

Point d'entrée d'une session Claude Code ouverte sur `~/project/VinaFoodService`.

## Le produit

SaaS multi-tenant de gestion des services alimentaires. Premier appel visé : un appel d'offres public (dossier local, hors du dépôt public). Tout part du
[dossier d'analyse](dossier-analyse/README.md) ; lire d'abord
[la validation de l'appel](dossier-analyse/01_analyse/03_validation_appel_offres.md). Les exigences minimales 4 et 5
sont éliminatoires pour un produit neuf. La direction tranche : partenariat ou premier client en production avant le dépôt.

## État au 3 décembre 2026

| Bloc | État |
|---|---|
| Appel d'offres → Markdown | Fait : 14 documents dans `00_sources/`, `scripts/convertir_documents_ao.py` |
| Analyse, exigences | Faites : synthèse, acteurs, validation ; EF-01 à 64, ENF-01 à 35, ES, EC ; matrice de traçabilité générée (aucune exigence sans story) ; opérations par rôle ; 14 questions au client |
| Architecture | Faite : solution et modules, C4 C1-C3, MCD, séquences, 7 BPMN 2.0 générés, déploiement, CI/CD, référentiels dynamiques, intégrations, sécurité ; ADR 0100 à 0104 |
| Roadmap, stories | Faites : lots 0 à F ; carnet VF-00a à VF-36 |
| Socle de code (VF-00a) | **Stabilisé**. Socle VinaMedic copié et renommé, modules de santé retirés. Serveur : tous les essais et les 61 scénarios BDD passent, ArchUnit vert, OpenAPI régénéré ; portes JaCoCo par classe : les 17 classes en défaut sont couvertes ou retirées (branche `fix/VF-00a-couverture`), à confirmer au prochain `mvn verify`. Client : `npm run verifier` vert (663 essais). E2E : compile, non joué. Conservation recalée sur le socle ([ADR 0105](adr/0105-categories-de-conservation-du-socle-alimentaire.md)) |
| VF-00b | **Fait** ([fiche](stories/VF-00b.md), [ADR 0106](adr/0106-gabarit-de-referentiels-applique-a-l-inscription.md)) : gabarit `services-alimentaires` (23 types, 113 valeurs) appliqué à l'inscription ; démonstration générée par `scripts/generer_demo_gabarit.py` ; BDD 16 |
| VF-01a | **Fait** ([fiche](stories/VF-01a.md)) : régions, sites (région, fuseau IANA, capacité), lieux de stockage typés (ex-« unités »), deux catalogues désignés ; écran « Sites et lieux de stockage » ; BDD 17. VF-01 est scindée en VF-01a, b, c, d |
| VF-01b | **Fait** ([fiche](stories/VF-01b.md)) : organisations partenaires (nature prestataire ou fournisseur, numéro externe), affectations datées des prestataires aux sites, sans chevauchement, fin unique ; écran « Organisations partenaires » (maquette `03-organisations`, écarts dans la fiche) ; BDD 18. Suite : VF-01c (portée), VF-01d (modification d'un site) |
| VF-01c | **Fait** ([fiche](stories/VF-01c.md)) : appartenance d'un utilisateur à une organisation partenaire ; ses permissions ne valent que sur les sites que le prestataire dessert au jour (aucun pour un fournisseur), résolues à chaque requête ; modale « Organisation de … » dans « Accès et rôles » ; BDD 19 ; démonstration « cheffe-prestataire » |
| VF-01d | **Fait** ([fiche](stories/VF-01d.md)) : modification d'un site (nom, région, fuseau, capacité) sous verrou optimiste (`GET` avec `ETag`, `PUT` avec `If-Match`, 409 nommant l'auteur) ; site fermé figé ; la fermeture termine les affectations ouvertes et refuse une affectation déjà prévue au-delà ; une affectation ne dépasse plus une fermeture fixée ; bouton « Modifier » (maquette 03 mise à jour) ; BDD 22 |
| VF-02 | **Fait** ([fiche](stories/VF-02.md), [ADR 0108](adr/README.md)) : module `catalogue` — denrées (code unique dans le tenant), allergènes (contient, traces), valeurs nutritives et valeurs quotidiennes (norme nommée), conversions (≤ 20), articles des fournisseurs (≤ 50), retrait ; ETag / If-Match ; écrans « Catalogue des denrées » et « Fiche denrée » (maquette 04, écarts dans la fiche) ; BDD 21 |
| VF-03 | **Fait** ([fiche](stories/VF-03.md), [ADR 0112](adr/0112-prix-en-ajout-seul-listes-chargees-et-quarantaine.md)) : modules `tarification` et `integration` — listes de prix chargées par fichier CSV contrôlé aux frontières (1 Mio, UTF-8 strict, 5 000 lignes, formules refusées), liste en erreur rejetée entière avec son rapport, prix en ajout seul (prix en vigueur déduit), variation au-delà du seuil du tenant (25 % par défaut) en quarantaine puis acceptée ou rejetée avec motif ; contrats d'approvisionnement (sites, prix convenus, tolérance) ; port publié `RepertoireArticles` (`catalogue`) ; trois permissions (`tarification.lire`, `.charger`, `.ecrire`) ; écrans « Prix et contrats », « Liste de prix » et « Contrat » (maquette 05) ; plan JMeter `vf03-prix-contrats` |
| VF-03b | **Fait** ([fiche](stories/VF-03b.md), [ADR 0139](adr/0139-perimetre-de-la-tarification-fournisseur-et-sites.md)) : périmètre de la tarification — le fournisseur rattaché (porté par les permissions effectives, lu en base) voit et charge ses seules listes, sans contrats ni écriture ; le chef de site d'un prestataire lit les listes et contrats des fournisseurs sous contrat non échu sur ses sites ; écritures de la conseillère sur tout le tenant ; références avec `perimetre` ; écran « Prix et contrats » adapté (maquette 05 complétée) ; BDD 27 ; e2e `vf03b-portee-tarification` ; rôle de démonstration « Fournisseur (portail) » |
| VF-03c | **Fait** ([fiche](stories/VF-03c.md)) : chargements d'un même fournisseur sérialisés — prix en vigueur, contrôle et ajout de la liste dans une transaction sous verrou consultatif de transaction `(tenant, fournisseur)` (`SerialisationChargements`, `pg_advisory_xact_lock`), fichier lu et validé hors verrou, attente bornée à 15 s puis 409 `tarification.liste.chargement-en-cours` |
| VF-04 | **Fait** ([fiche](stories/VF-04.md), [ADR 0113](adr/0113-versions-de-recette-immuables-allergenes-calcules-mise-a-l-echelle.md)) : module `recette` — un mets par recette (nom normalisé unique dans le tenant), versions immuables une fois activées (déclencheurs de la base : brouillon seul modifiable, cycle brouillon → active → remplacée, une active et un brouillon au plus par contrainte d'exclusion), contenu complet du brouillon (portions, portion servie, pertes et rendement, cuisson, maintien, ≤ 60 ingrédients, ≤ 40 étapes, ≤ 10 ustensiles), allergènes calculés des denrées (`CONTIENT` l'emporte sur `TRACES`), mise à l'échelle avec conversion vers l'unité principale ; port publié `RepertoireDenrees` (`catalogue`) ; quatre permissions (`recette.lire`, `.ecrire`, `.proposer`, `.approuver`, celle-ci sur tout le tenant) ; écrans « Bottin de recettes », « Fiche recette » et « Brouillon de recette » (maquette 06) ; BDD 25 ; plan JMeter `vf04-recettes`. Photos : **VF-04b** |
| VF-05 | **Fait** ([fiche](stories/VF-05.md), [ADR 0115](adr/0115-gabarit-de-recette-substituts-declares-par-composante.md)) : gabarits — au plus 10 substituts par ingrédient (denrée active de la même catégorie, quantité et unité propres ; table `recette.substitut` immuable avec sa version), contrôlés à la saisie et à l'activation ; variante lue par `?substitution=rang:denrée` (contenu effectif mis à l'échelle, allergènes recalculés, rien d'enregistré) ; `DenreeRepertorieeVue.categorieId` ; références `categories` ; fiche (choix de la composante, variante annoncée) et brouillon (substituts) ; BDD 28 ; e2e `vf05-gabarits` ; démonstration « Sauté de protéines ». Nutrition : **VF-05b** ; coût : VF-06 |
| VF-07 | **Fait** ([fiche](stories/VF-07.md)) : modules `prevision` (contingents, cédules par site, plafonds par tenant) et `menu` (cycle par site calé sur le plus long séjour, règle de calage injectée et publiée, journées d'exception, calendrier de 62 jours) ; écrans « Contingents et cédules » et « Cycles de menus » ; BDD 20 |
| VF-16 | **Fait** ([fiche](stories/VF-16.md)) : présences réelles par repas (correction par nouvelle saisie), facteurs déclarés (travaux, événements, effet en %), paramètres versionnés du tenant ; prévision expliquée par stratégie (`contingents`, `correction-ecarts` avec repli publié, ADR 0104) ; écran « Prévisions de présence » (maquette 11, écarts dans la fiche) ; BDD 23 ; profil « chef de cuisine » |
| VF-26 | **Fait** ([fiche](stories/VF-26.md), [ADR 0111](adr/0111-provisionnement-scim-par-tenant-groupes-et-second-facteur-de-l-administration.md)) : point SCIM 2.0 du tenant (`/scim/v2`, jeton émis une fois, empreinte seule), comptes provisionnés rattachés au fournisseur actif, groupes provisionnés et rôles liés (attributions `federation` recalculées), second facteur exigé pour les permissions **marquées administratives** au catalogue (preuve `amr`/`acrs` configurable, méthodes à facteur unique refusées, pas d'auto-enfermement), quota SCIM par tenant (429), séparation des pouvoirs sur les groupes, sujet opaque ; écran « Fédération et provisionnement » (maquette 23 mise à jour) ; BDD 24 |
| VF-32 | **Fait** ([fiche](stories/VF-32.md), [ADR 0114](adr/0114-releves-quotidiens-des-licences-en-ajout-seul.md)) : relevé quotidien planifié des utilisateurs actifs et des sites actifs par tenant (jour du fuseau du tenant, idempotent, ajout seul `SELECT, INSERT`, RLS forcée, hors `detruire_tenant`) ; port commun `DenombrementSites` (implémenté par `organisation`) ; lectures du tenant (`licences.lire`, administrative) et de la console (portée du tenant désigné) ; écran « Licences et utilisation » et section de la fiche d'un tenant (maquette 23 mise à jour) ; BDD 26 ; plan JMeter `vf32` |
| Maquettes | **Faites** ([maquettes/](maquettes/README.md)) : système de design (contrastes calculés, clair et sombre), carte de navigation par rôle, 24 fiches d'écran, 40 SVG générés (portable, tablette hors ligne, téléphone du résident) |
| Dépôt | `main` et `develop` sur https://github.com/faliherizo/VinaFoodService (**public**). L'appel, le dossier d'analyse, les rapports de sécurité et tout PDF ou fichier Office sont exclus (`.gitignore`) et retirés de l'historique : ils restent sur le poste seulement |

## Prochaines étapes, dans l'ordre

1. Le lot A : VF-01 à VF-10. Au plus 2 agents à la fois, sur des stories indépendantes. Chaque story a sa branche
   `feature/VF-xx`, passe la revue `gardien-architecture`, puis se fusionne dans `develop`. Une story qui touche l'interface
   suit la maquette de son écran ([maquettes](maquettes/README.md)) ; un écart se justifie dans la fiche et met la maquette à
   jour dans le même changement.
2. Tests : essais ciblés et BDD par story ; `mvn verify`, `npm run verifier` et les e2e en fin de série ou avant une livraison.
3. Dettes héritées ([ADR 0100](adr/0100-socle-repris-de-vinamedic.md)) :
   - `referentiel` garde les « types d'identifiant » de patient (la vérification d'identifiant est retirée) ;
   - `ProprietesChiffrement` (clés `vinafood.chiffrement.*`, secret Terraform) n'a plus d'usage : à retirer, ou à réserver au chiffrement d'une donnée alimentaire sensible ;
   - le rendu PDF/A-UA (`commun.infrastructure.pdf`) est gardé pour les bons de commande (VF-09) et les rapports ;
   - `audit.consultation_sensible.patient_id` et la détection par démasquage n'ont plus d'émetteur (ST-12 a) ;
   - `IndicateurTableau` cite des permissions de santé (VF-25) ;
   - `TypeNotification` garde `ALERTE_PORTEUR`, `MESSAGE_EN_EXCEPTION` et `COMPLICATION` (VF-14) ;
   - messages serveur (`microbiologie.*`…) et textes i18n des écrans retirés, dont le corps de la page vitrine ;
   - permissions `microbiologie.*` dans `identite/demo.sql` et `identite/volume.sql` ;
   - `pentest/` (9 suites utilisent des patients comme données témoins) et `perf/outils/generer-plans` à recaler ;
   - specs e2e retirées (notifications MT-08, sécurité ST-12 a) à réécrire avec des déclencheurs alimentaires ;
   - environ 44 fichiers citent encore l'antibiogouvernance ou un établissement de santé (docs, `infra/`, exemples) ;
   - `docs/README.md` renvoie à des rapports de sécurité exclus du dépôt public ;
   - `referentiel/volume.sql` (catalogues de santé du jeu de mesure) et `e2e/donnees/mt04-catalogues.json` (exemples de santé) ;
   - les attributs de valeur et la hiérarchie des catégories, reportés à VF-02, VF-06 et VF-07 (ADR 0106) ;
   - le gabarit ne désigne pas encore les catalogues de types de site et de lieu à l'inscription (VF-01a, hors périmètre) ;
   - `e2e/src/api.ts` (`uniteDeConsommation`) et le plan JMeter du rapport citent encore les unités de soins ; mesures `mt03` des nouvelles routes à faire ;
   - `perf/outils/generer-plans` régénère encore les plans de santé retirés (`st*`, `vm*`) : ne commiter que les plans voulus ;
   - le contexte Liquibase `volume` échoue dans `identite` (`volume-vm13b-signature` : `identite.parametres_connexion_locale` absente à ce point de l'ordre), déjà sur `develop` ;
   - aucun essai n'applique les contextes `demo` et `volume` : vérifiés à la main pour VF-01a et VF-01b (base issue de `develop` puis migrée, et base neuve) ;
   - l'unicité des affectations n'est pas garantie par la base (contrainte d'exclusion `daterange`, `btree_gist`) : course possible entre deux administratrices (VF-01b, hors périmètre) ;
   - écrans d'administration (sites, partenaires) : les commandes d'écriture s'affichent aussi à qui n'a que la lecture (403 au clic) ; dates affichées en ISO brut, sans `Intl.DateTimeFormat` ;
   - VF-01d : une affectation et une fermeture simultanées du même site ne sont pas sérialisées (même dette que le chevauchement, VF-01b) ; la modale de modification ne propose pas le type du site ; mesures `mt03` de `GET`/`PUT /api/v1/installations/{id}` à faire ;
   - VF-01c : pas encore de politique RLS `app.sites` (défense en profondeur, ADR 0101) — elle viendra avec la première table portant `site_id` (VF-07) ; la restriction ne joue que là où un gestionnaire consulte `PorteeUtilisateur` : un utilisateur rattaché garde l'accès aux routes sans site (référentiels, accès) que ses rôles permettent ; chaque nouveau module devra filtrer par site ;
   - VF-01c : supprimer une organisation partenaire n'existe pas encore ; une appartenance vers une organisation disparue ne donne aucun site (échec fermé) et la modale la signale ;
   - VF-01c : `AppartenanceOrganisationJpa` porte `@Id utilisateurId` seul (la clé `(locataire_id, utilisateur_id)` est en base et la RLS isole) : passer à `@IdClass` à la prochaine entité composite ; l'OpenAPI annonce 200 au lieu de 204 pour PUT et DELETE ; la matrice du pentest ne distingue pas encore une population « utilisateur rattaché » ; aucun essai d'architecture n'impose qu'un nouveau gestionnaire filtre par `PorteeUtilisateur` ; e2e sans état d'erreur de la modale (couvert par les essais du client) ; jeu `volume` sans appartenances, donc mesures MT-07 sur un utilisateur rattaché à refaire avec `EXPLAIN` ;
   - VF-07 : suites de contrat manquantes (`RotationsSite`, `ContingentLecture`, `SitesMenu`, `SitesPrevision`, `JourneesThematiques`, passerelles HTTP du client) ; pas de verrou optimiste sur le cycle (VF-08) ; tir JMeter `vf07` non joué ; la politique RLS `app.sites` reste à bâtir pour `prevision.cedule` et `menu.cycle_menus` (ticket transverse, ADR 0101) ;
   - VF-02 : aucun index pour la recherche « contient » (`pg_trgm` à mesurer) ; jointure des collections filles sur `denree_id` sans `locataire_id` ; le fournisseur reçoit 403 jusqu'à VF-09 ; plan JMeter `vf02` en lecture seule ; le contexte Liquibase `volume` échoue dans `organisation:volume-001-structure` (colonne `fuseau` NOT NULL) ;
   - VF-16 : météo non raccordée (connecteur `integration`, facteur `METEO` « non disponible ») ; suites de contrat manquantes pour `TypesPrevision` et la passerelle HTTP du client ; politique RLS `app.sites` à étendre à `prevision.presence_reelle` et `prevision.facteur` ; tir JMeter `vf16` non joué ;
   - VF-26 : un compte supprimé (désactivé) puis recréé par `POST` rend 409 au lieu d'être réactivé ; le plafond des licences rend 409 `uniqueness` au point SCIM ; la protection de l'administration ajoute une lecture par requête (cache court à mesurer) ; aucun client SCIM dans la pile locale (essai réel avec Entra manuel) ; le BDD ne couvre que les routes d'administration (le point `/scim/v2` l'est par `ScimControllerTest`) ; tir JMeter `vf26.jmx` (création de comptes, PATCH à 10 000 membres) non joué ; recalcul fédéré immédiat après un retrait manuel à faire ;
   - VF-03 : portée du fournisseur et du chef de site : livrée par **VF-03b** (ADR 0139) ; chargements simultanés d'un même fournisseur : livrés par **VF-03c** ; XLSX non pris en charge (CSV seulement) ; listes de prix par API et traitement asynchrone : VF-28 ; contrôle des factures contre les prix convenus et avenants : VF-21 ; e2e `vf03-prix-contrats.spec.ts` écrits mais non exécutés (Playwright non lancé) ; tir JMeter `vf03-prix-contrats` non joué (le plan charge désormais un fichier de 5 000 lignes, second groupe) ;
   - VF-04 : photographies et impression de la fiche : story **VF-04b** ; abandon d'un brouillon et retrait d'un mets non prévus (VF-08) ; catalogue « Modes de cuisson » absent du gabarit d'inscription v1 (la démonstration le crée) ; recherche « contient » du bottin sans index trigramme (`pg_trgm` à mesurer, comme VF-02) ; e2e `vf04-recettes` écrits mais non exécutés (Playwright non lancé) ; tir JMeter `vf04-recettes` non joué ;
   - VF-32 : épuration des relevés au-delà de 10 ans d'un tenant détruit (`retention`) ; tableau consolidé de la console ; export CSV des relevés ; tir JMeter `vf32` non joué ;
   - les en-têtes `Location` des créations de partenaires et d'affectations visent des ressources sans `GET` (celle d'un site en a un depuis VF-01d).

## Base locale

VF-00a et VF-00b ont réécrit des changesets de **démonstration** (contexte `demo`). Le produit n'a jamais été déployé, et la
production n'est pas concernée. Une base locale migrée avant le 3 décembre 2026 échoue à la validation des sommes de contrôle
Liquibase : recréez-la avec `docker compose down -v && docker compose up -d postgres`. À partir de maintenant, toute évolution
passe par un **nouveau** changeset.

## Pile locale

Ports : PostgreSQL 55446, API 8121 (mesure) et 8122 (E2E), client 5191 ; pile conteneurisée : API 8123, client 5196, Keycloak
8125, bac à sable Entra 8126. Ils sont distincts de VinaMedic (55436, 8103, 5186…) et de PCI.
