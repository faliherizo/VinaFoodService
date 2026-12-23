# ADR 0196 — Détection des accès anormaux lue au journal des accès : échecs d'authentification répétés et exports massifs

- **Statut :** Accepté · **Date :** 2026-12-22 · **Story :** VF-76 · **Exigences :** ENF-29 (événements de sécurité détectés,
  signalés, suivis et clos), ENF-05 (minimisation), ENF-25 (protection de l'API)
- **Remplace en partie :** la règle 1 de ST-12 a reprise de VinaMedic (seuil de **démasquages** d'identifiants) · **Applique :**
  [ADR 0045](0045-annuaire-ldaps-direct-et-second-facteur-hors-reseau.md) (journal des accès en ajout seul),
  [ADR 0005](0005-configuration-dynamique-par-catalogues.md) (seuils = données du tenant),
  [ADR 0040](0040-edition-concurrente-verrou-optimiste.md) (version lue, `If-Match`),
  [ADR 0104](0104-recommandations-explicables-par-strategies.md) (facteurs publiés),
  [ADR 0130](0130-reception-des-commandes-attestation-et-entree-en-inventaire.md) (port commun publié par un module pour éviter un
  cycle), [ADR 0189](0189-portabilite-entre-sgbd-hql-et-ports-de-capacite.md) (HQL, `VerrouTransactionnel`),
  [ADR 0105](0105-categories-de-conservation-du-socle-alimentaire.md) (catégories `JOURNAL_ACCES` et `EVENEMENTS_SECURITE`)

## Contexte

Le module `incident` hérité de VinaMedic ouvre un événement de sécurité quand un utilisateur **démasque** trop d'identifiants de
personnes dans une fenêtre. VinaFoodService ne garde aucun identifiant masqué : aucun écran ne démasque rien, personne n'appelle
`ConsignerConsultationGestionnaire`, et le scénario BDD 80 l'appelait lui-même (VF-62, « Points ouverts »). La détection n'avait donc
aucun déclencheur réel.

Ce que l'application **observe réellement** :

| Signal | Observable ? | Tenant et sujet dignes de foi ? |
|---|---|---|
| Mot de passe d'un compte local refusé (`OuvrirSessionLocaleGestionnaire`) | Oui : l'API vérifie elle-même | Oui : tenant résolu par son code, sujet inscrit seulement si le compte existe |
| Mot de passe refusé par l'annuaire LDAPS (`OuvrirSessionAnnuaireGestionnaire`) | Oui : l'API fait la liaison | Oui, mêmes règles |
| Second facteur ou réauthentification refusés | Oui | Oui : la personne a déjà franchi une première étape |
| Échec chez un fournisseur OIDC externe (Keycloak, Entra ID) | **Non** : l'échec a lieu chez le fournisseur ; l'API ne voit qu'un jeton refusé | **Non** : avant validation, le tenant et le sujet d'un jeton ne sont que des affirmations ; les compter laisserait un tiers ouvrir des événements au nom de n'importe qui |
| Refus 403 d'un jeton valide | Oui | Oui, mais bruyant (rôle retiré en cours de session, préchargement) ; hors de cette décision |
| Export de fichier demandé par une personne | Oui, route par route | Oui : jeton validé, tenant inscrit et actif |

Le journal des accès d'`identite` (ADR 0045) consigne déjà, en ajout seul et dans une transaction propre, chaque refus de connexion,
de second facteur et de réauthentification, sans mot de passe, code ni jeton, et sans le sujet quand le compte est inconnu (ce peut
être un mot de passe saisi dans le mauvais champ). Il a sa catégorie de conservation (`JOURNAL_ACCES`, ADR 0105).

Les exports de fichiers par une personne sont : l'export complet du tenant (`portabilite`), l'export du journal de configuration et
le dossier de preuves (`audit`), le CSV du contrôle des prix (`finance`), le rapport de coûts en CSV et en PDF (`pilotage`). Les
préfactures relèvent de la console de la plateforme (aucun tenant client) ; les échanges OData et les connecteurs sont des envois
sortants de machine à machine.

Contraintes : `incident` ne peut pas dépendre d'`identite` (`identite` → `notification` → `incident` fermerait un cycle) ; la
détection ne doit ni retarder, ni faire échouer, ni distinguer une réponse de connexion (un délai propre aux comptes existants
permettrait de les énumérer) ; elle ne doit jamais devenir un moyen de verrouiller autrui.

## Options

| Option | Pour | Contre | Retenue |
|---|---|---|---|
| A. Garder le démasquage et attendre un écran qui démasque | Aucun code | Fonction sans déclencheur : code mort, preuve d'ENF-29 fabriquée par le scénario | Non |
| B. Compter les jetons refusés (401) par tenant et sujet du jeton | Couvre Keycloak et Entra | Valeurs non vérifiées : un tiers fabrique des refus au nom d'un autre tenant (bruit, déni de service de la file des événements) | Non |
| C. **Une seule source, le journal des accès** : refus déjà consignés, plus une nature `EXPORT_DONNEES` consignée par interception des routes d'export ; détection différée hors de la requête | Données déjà minimisées et conservées ; un seul comptage HQL ; aucune donnée nouvelle à retenir | Les échecs chez un fournisseur OIDC externe restent invisibles | **Oui** |
| D. Table d'observations propre à `incident` | Indépendant d'`identite` | Copie du journal des accès, nouvelle catégorie de conservation et ses fonctions PL/pgSQL à reprendre | Non |

## Décision

**Option C.**

1. **Sources.** Deux genres d'activité surveillée, lus au journal des accès :
   - `ECHEC_AUTHENTIFICATION` : natures `CONNEXION_REFUSEE`, `SECOND_FACTEUR_REFUSE`, `REAUTHENTIFICATION_REFUSEE` **qui nomment un
     compte du tenant**. Un identifiant inconnu n'est ni inscrit ni compté ; son volume reste borné par le débit (429, par origine
     réseau et par organisation).
   - `EXPORT` : nouvelle nature `EXPORT_DONNEES`. L'annotation `@ExportDonnees(code)` (`commun.application.annotation`) marque les
     six routes d'export ci-dessus ; un aspect d'`identite` consigne, après une réponse réussie, une entrée qui porte le sujet du
     jeton et le code de l'export (aucune adresse réseau, aucun paramètre de la demande). Volume = **nombre d'exports**, pas de
     lignes : seule mesure commune à des fichiers ZIP, CSV et PDF.
2. **Publication.** L'entrée surveillée publie, dans sa transaction propre, `ActiviteAccesConsignee(tenant, sujet, genre)`
   (`commun.domaine.evenement`). Le comptage est le port commun `ActiviteAcces` (`commun.application.port`, publié par `identite`
   comme `StocksInventaire` l'est par `inventaire`) : une requête HQL `count`/`min` sur le tenant, le sujet, les natures du genre et
   la fenêtre. L'index partiel `journal_acces_sujet_ix (locataire_id, sujet, horodatage DESC) WHERE sujet IS NOT NULL` sert cette
   lecture : le tenant et le sujet par égalité, la fenêtre par intervalle ; seule la nature reste à filtrer (plan relevé sous la RLS
   et le rôle applicatif, fiche VF-76).
3. **Détection différée.** `incident` écoute l'événement **après la validation** de l'entrée et confie la détection à un exécuteur
   d'un seul fil, à file bornée (10 000) ; file pleine, le signal est abandonné : un avertissement au premier abandon (genre, tenant ; aucun sujet), puis un résumé
   (nombre) quand la file reprend. À l'arrêt de l'instance, la détection en cours est interrompue et les signaux en file sont perdus,
   sans reprise, en un seul message qui donne leur nombre. La
   réponse de connexion ou d'export ne dépend donc ni du temps, ni de l'issue de la détection. La détection s'exécute dans sa propre
   transaction, sous le verrou transactionnel `(tenant, genre, sujet)` : un seul événement par sujet, par genre et par fenêtre,
   même entre instances.
4. **Seuils = données du tenant.** Deux règles, `echecsAuthentification` et `exports`, chacune un seuil (1 à 1 000) et une fenêtre
   (1 à 1 440 minutes), versionnées (`GET` rend `ETag` et `version` ; `PUT` exige `If-Match`, 409 nomme l'auteur) et journalisées au
   journal de configuration. Sans réglage, les valeurs de la plateforme s'appliquent à la version 0 :
   **10 échecs en 15 minutes** et **20 exports en 60 minutes** (`vinafood.securite.detection.*`). Un événement s'ouvre **au-delà**
   du seuil.
5. **Ce que produit la détection** (existant du module) : un événement de sécurité ouvert, de nature
   `ECHECS_AUTHENTIFICATION_REPETES` ou `EXPORTS_MASSIFS`, rubriques préremplies (nombres et sujet technique seulement), et son
   signalement `EvenementSecuriteSignale`, d'où les avis préparés aux destinataires désignés. Ses **facteurs** sont publiés avec lui
   : genre, nombre constaté, seuil et fenêtre appliqués. La détection **n'agit jamais sur le compte** : ni verrouillage, ni
   suspension ; le seul frein automatique reste le délai progressif borné du compte local (ADR 0039).
6. **Démasquage retiré.** La consignation des consultations (`ConsignerConsultationGestionnaire`, sa commande, l'événement
   `ConsultationConsignee`, le port d'écriture `ConsultationSensibleRepository` et son adaptateur), le port `ActiviteConsultations`
   et l'écouteur d'`incident` sont supprimés : sans écran qui démasque, ils n'ont aucun appelant. La lecture du journal des
   consultations, le dossier de preuves et la catégorie `CONSULTATIONS_SENSIBLES` restent, pour les entrées déjà conservées. La
   nature `ACCES_ANORMAL` reste lisible pour les événements déjà ouverts ; plus rien ne la produit. Les seuils de démasquages
   enregistrés sont effacés : leur sens ne se transpose pas aux nouvelles règles.

## Conséquences

- (+) La détection a deux déclencheurs réels ; le scénario 80 passe par la vraie connexion locale et le vrai export.
- (+) Aucune donnée personnelle nouvelle : le journal des accès et sa conservation existent ; l'événement ne porte que le sujet
  technique et des nombres.
- (+) Aucun canal d'énumération : la réponse de connexion est la même, au même coût, que la détection ait lieu ou non ; la détection
  ne verrouille personne.
- (−) Les échecs chez Keycloak ou Entra ID ne sont pas vus : le tenant qui délègue l'authentification surveille les journaux de
  connexion de son fournisseur (hypothèse de travail consignée).
- (−) Un export est compté à son autorisation, pas à la fin du téléchargement (l'export complet est diffusé en flux).
- (−) Détection asynchrone : l'événement suit le signal de quelques millisecondes ; à l'arrêt de l'instance, les signaux en file
  sont perdus, sans reprise (le journal des accès garde leurs entrées ; aucune reprise rétroactive).
- (−) Angle mort : les refus opposés pendant le délai progressif du compte local (ADR 0039) ne sont pas comptés comme échecs.
- (−) Angle mort : les téléchargements unitaires ne sont pas des exports — bon de commande PDF, pièce jointe d'une demande, photo de
  recette, gabarit de reprise vide, rapport d'un lot de reprise déposé par l'utilisateur, préfactures de la plateforme (hors tenant).
  Leur répétition n'est pas détectée. Chacun figure, avec son motif, dans la liste d'exclusion de l'essai qui relève les routes.
- (−) Si l'écriture au journal échoue après un export réussi, le fichier est remis quand même (pas de 500 pour un fichier déjà
  produit) ; l'échec est journalisé sans le sujet, et cet export échappe à la détection.
- (−) Les refus 403 répétés et la pulvérisation de mots de passe sur des comptes inconnus ne sont pas détectés ; une troisième
  source s'ajouterait comme un genre de plus, sans changer le reste.
- Pour ajouter une route d'export : l'annoter `@ExportDonnees("module.export")` ; un essai d'intégration relève les routes annotées
  et les compare à la liste attendue. Essai inverse : toute route qui remet un fichier (`byte[]`, flux, `Resource`) est annotée ou
  figure, avec son motif, dans la liste d'exclusion.
