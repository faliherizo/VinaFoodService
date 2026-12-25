# Hypothèses de travail sur cinq questions ouvertes au client

État au 19 décembre 2026. Cinq fonctions attendaient la réponse du client : la devise étrangère, le changement de prestataire, le
portail du fournisseur, la plateforme comptable et l'avis au résident. Elles sont désormais **livrées sur une hypothèse de travail
explicite**, plutôt que laissées en suspens.

Chaque hypothèse respecte les mêmes trois règles :
1. **le comportement actuel reste le défaut** quand c'est possible, et la nouvelle fonction s'active par une donnée du tenant
   (ADR 0005) ;
2. **la réponse du client ne change qu'une donnée ou un adaptateur**, jamais le domaine ;
3. **rien de nominatif n'est conservé sans nécessité** (minimisation des renseignements personnels).

| Question | Constat dans le code | Risque si l'on attend | Hypothèse retenue | Si le client répond autrement | Story · ADR |
|---|---|---|---|---|---|
| Q-30 Avis au résident | Le résident suit l'état dans « Mes demandes » ; il n'est connu que par son sujet, sans adresse | Le résident découvre un refus ou une demande de précision trop tard pour réagir avant l'événement | Avis par courriel **facultatif et consenti, par demande** ; l'adresse est effacée dès que la demande est finale ; le message ne contient que le lien ; canal activé par le tenant | Texto : un nouvel adaptateur du port d'expédition ; aucun avis : le tenant désactive le canal | VF-43 · [ADR 0171](../adr/0171-avis-au-resident-courriel-consenti-par-demande.md) |
| Q-33 Devise étrangère | Budgets, factures et écritures portent une devise. La consommation et la vue d'ensemble **additionnent sans convertir**, et l'imputation d'un achat force le CAD | Une facture en dollars américains fausse en silence le budget consommé | **Devise de tenue du tenant** (CAD par défaut) ; **taux de change datés**, donnée du tenant ; une facture étrangère est convertie au taux en vigueur à sa date ; le taux est publié ; sans taux, la saisie est refusée ; un budget est tenu dans la devise de tenue | Taux importés de SAP : une source de plus pour le même référentiel ; aucune devise étrangère : rien à faire, le CAD reste la seule devise | VF-44 · [ADR 0172](../adr/0172-devise-de-tenue-et-taux-de-change-dates.md) |
| Q-34 Changement de prestataire | Un budget est **unique par site et exercice** et garde le prestataire de sa saisie ; les affectations des prestataires aux sites sont pourtant datées | Un changement de prestataire en cours d'exercice ne peut pas être budgété ; la vue du nouveau prestataire montre le budget et les coûts de l'ancien | **Un budget par site, exercice et prestataire, borné à sa période de service** ; chaque écriture est attribuée au budget dont la période couvre sa date ; la vue du site additionne ses budgets | Répartition décidée autrement (prorata) : seul le calcul de la période change ; un seul prestataire par exercice : la période couvre l'exercice entier, soit le comportement actuel | VF-45 · [ADR 0173](../adr/0173-budget-par-prestataire-borne-a-sa-periode-de-service.md) |
| Q-34 (suite) Part du prestataire | La portée ne publie que des sites : une personne d'un prestataire voit, sur un site partagé, le budget, les écritures et les saisies du prévisionnel de son prédécesseur ; les attributions de rôles et le rattachement à une organisation ne sont pas datés | Fuite entre organisations (ENF-24) ; EF-52 servie au sens large seulement | La portée publie une **part du budget** positive (site entier, part du prestataire, aucune) ; la part est faite de **ses budgets et des jours que leurs périodes couvrent** (attribution de VF-45) ; sans budget à lui sur un site, il n'y voit aucune écriture ; chaque saisie du prévisionnel est **attribuée au prestataire qui l'écrit**, qui ne lit que les siennes, dans les semaines de ses affectations ; le donneur d'ordre lit sa propre dernière saisie si elle est la plus récente, sinon la somme des dernières saisies de chaque prestataire ; les saisies antérieures, sans prestataire, ne sont lues que par lui ; un site quitté reste hors de sa portée (portée datée non livrée) ; le site entier se déduit de l'absence de rattachement (marqueur positif du donneur d'ordre : point ouvert) | Part selon les affectations : seule la condition de restriction change ; saisies partagées par semaine : lire la dernière sans condition d'auteur ; total du donneur d'ordre toujours prioritaire : ne plus comparer les instants ; consultation des sites quittés : dater rôles et rattachement, puis une portée datée au socle | VF-75 · [ADR 0195](../adr/0195-portee-publie-le-prestataire-rattache-part-du-budget.md) |
| Q-34 (suite) Donneur d'ordre et portée datée | Le site entier se déduisait de l'absence de rattachement ; l'appartenance à une organisation n'était pas datée | Un compte inscrit sans rattachement voyait tout le site (escalade de portée, ENF-24) ; la portée d'un prestataire ne suivait pas sa période | Le **donneur d'ordre est un rattachement positif** (`donneur_ordre`) ; **sans appartenance en vigueur, aucune permission** ; l'appartenance est un **historique daté** `[début, fin)`, posé par le serveur au jour ; la portée suit la période en vigueur aujourd'hui. La lecture à une date passée n'est pas livrée : elle attend des attributions de rôles datées, une portée datée au socle et une règle pour un budget à cheval sur un début d'appartenance | Donneur d'ordre déduit (comportement antérieur) : retirer la condition `donneur_ordre` ; dates saisies par l'administratrice : accepter `debut` dans la demande et le borner ; lecture à une date passée : passer le jour à `cibleDuSujet` une fois les rôles datés | VF-85 · [ADR 0201](../adr/0201-donneur-d-ordre-rattache-positivement-appartenance-datee.md) |
| Q-31 Portail du fournisseur | Le fournisseur lit déjà ses factures et les demandes qui lui sont émises ; seul l'acheteur consigne sa réponse | L'acheteur doit ressaisir les réponses reçues par courriel, ce qui retarde le crédit | Le **fournisseur répond lui-même** dans le portail, sur ses seules demandes émises ; l'acheteur peut toujours consigner. Le canal de la réponse est déterminé par le serveur et publié. Le tenant choisit qui répond. Un avis part aux destinataires désignés | Le tenant ne garde que la consignation par l'acheteur : c'est un paramètre | VF-46 · [ADR 0174](../adr/0174-reponse-du-fournisseur-par-le-portail.md) |
| Q-06 Plateforme comptable | Le connecteur OData suit les hypothèses H1 à H6 ; les noms des collections et des champs, ainsi que le mode d'envoi du secret, sont **dans le code** | Le moindre écart de nommage avec la plateforme réelle impose une livraison | **Profil OData du connecteur**, donnée du tenant versionnée : noms des collections et des champs, champ du filtre incrémental, mode d'envoi du secret. Les défauts sont H1 à H6, et chaque nom est validé comme identifiant OData | Un protocole autre qu'OData (fichier, SOAP) : une nouvelle passerelle inscrite au registre existant | VF-47 · [ADR 0175](../adr/0175-profil-odata-parametrable-du-connecteur-comptable.md) |

## Ordre de réalisation

- **VF-43** touche `traiteur` et `notification`. Elle peut commencer tout de suite.
- **VF-44 à VF-47** touchent `finance` et `integration`. Elles commencent après la fusion des suites de VF-21, VF-22 et VF-27
  (VF-41), qui modifient les mêmes classes.
- L'ordre est **VF-44**, puis **VF-45**, puis **VF-46**, puis **VF-47**. La conversion de devise passe en premier parce que
  l'attribution par prestataire additionne des montants déjà convertis.

## Suite de VF-30 : coût des services de traiteur servis (VF-48)

La « facturation des services de traiteur », suite inscrite au carnet après VF-30, n'est pas exigée explicitement par l'appel. Elle
est livrée sur la même méthode, sans attendre le client.

| Sujet | Constat dans le code | Risque si l'on attend | Hypothèse retenue | Si le client répond autrement | Story · ADR |
|---|---|---|---|---|---|
| Coût des services de traiteur | Un service servi sort ses denrées de l'inventaire au coût moyen pondéré, mais **rien n'atteint le budget** du site | La consommation du site sous-estime ce qu'il sert ; le coût d'un service reste inconnu du chef | **Imputation interne** au budget du site : valeur des sorties + forfait par personne du type (donnée du tenant, 0 par défaut), une fois par demande, après validation, file de reprise ; catégorie au choix du tenant (consommation, engagement, aucune) ; **aucune facture au résident** | Facturation au résident ou à un centre de coûts : nouvelle source de la finance abonnée au même événement ; aucune imputation : catégorie « aucune » | VF-48 · [ADR 0176](../adr/0176-imputation-interne-des-services-de-traiteur-servis.md) |

## Suite de VF-39 : prix facturé comparé au prix convenu (VF-60)

VF-39 laissait à confirmer la comparaison du prix **facturé** au prix convenu, en plus du prix reçu. Elle est livrée sur la même
méthode, sans attendre le client.

| Sujet | Constat dans le code | Risque si l'on attend | Hypothèse retenue | Si le client répond autrement | Story · ADR |
|---|---|---|---|---|---|
| Prix facturé contre prix convenu | Le contrôle « prix reçu hors intervalle » ne lit que le prix de substitution saisi à la réception ; le prix facturé n'est contrôlé que dans l'écran hebdomadaire du conseiller aux achats | Un prix facturé au-dessus de l'accord fausse les coûts sans paraître parmi les anomalies que le gestionnaire examine, justifie ou exclut | **Sixième contrôle de cohérence**, actif par défaut : chaque ligne de facture rapprochée d'une réception attestée et du **prix convenu au contrat** en vigueur le jour de la livraison (le même rapprochement que l'écran des prix facturés) ; anomalie au-delà de la tolérance en pourcentage du tenant (2 % par défaut, élargie par celle du contrat) **et** de la tolérance en montant de la ligne (0 par défaut) ; un prix de liste n'est pas comparé | Comparer aussi au prix de liste : un filtre à retirer dans le rapprochement ; autres tolérances : données du tenant ; aucun contrôle : le tenant désactive le type | VF-60 · [ADR 0187](../adr/0187-prix-facture-rapproche-du-prix-convenu-controle-de-coherence.md) |

La **définition de la clôture de période** (VF-39 : mois civil du jour concerné, clos N jours après sa fin) reste à confirmer.

## Suite de VF-62 : source réelle de la détection d'accès anormaux (VF-76)

L'appel demande que les événements de sécurité soient détectés et signalés (ENF-29) sans dire quels accès sont « anormaux » pour un
service alimentaire. La détection héritée comptait des démasquages d'identifiants que le produit ne fait pas.

| Sujet | Constat dans le code | Risque si l'on attend | Hypothèse retenue | Si le client répond autrement | Story · ADR |
|---|---|---|---|---|---|
| Accès anormal | Aucun écran ne démasque d'identifiant ; la détection n'avait aucun déclencheur. Le journal des accès consigne déjà les refus de connexion, de second facteur et de réauthentification | ENF-29 démontrée par un appel fabriqué ; aucun signal réel ne serait signalé | **Échecs d'authentification répétés** sur un compte du tenant (10 en 15 minutes par défaut) et **exports massifs** par une personne (20 exports de fichiers en 60 minutes par défaut) ; seuils et fenêtres réglables par le tenant ; événement ouvert et signalé, jamais de verrouillage automatique | Autres seuils : données du tenant ; autre signal (refus 403 répétés, volume en lignes) : un genre d'activité de plus au journal des accès ; verrouillage automatique : décision du client, à écrire dans un ADR (risque de déni de service) | VF-76 · [ADR 0196](../adr/0196-detection-des-acces-anormaux-par-le-journal-des-acces.md) |
| Fournisseur d'identité externe | Avec Keycloak ou Entra ID, le mot de passe est vérifié chez le fournisseur ; l'API ne voit que des jetons refusés, dont le tenant et le sujet ne sont pas vérifiables | Compter ces refus laisserait un tiers ouvrir des événements au nom d'un autre tenant | Seules les connexions vérifiées par l'API (compte local, annuaire LDAPS) sont comptées ; le tenant qui délègue l'authentification surveille les journaux de connexion de son fournisseur | Relevé des journaux du fournisseur : connecteur à concevoir (API de journaux d'Entra ID), même genre d'activité | VF-76 · [ADR 0196](../adr/0196-detection-des-acces-anormaux-par-le-journal-des-acces.md) |

## Suites de VF-31 : export des anomalies et conservation du journal des saisies (VF-83)

VF-31 laissait ouvertes deux questions : le format de l'export des anomalies (Q-39) et la durée de conservation du journal des
saisies (Q-38). Elles sont livrées sur la même méthode, sans attendre le client.

| Question | Constat dans le code | Risque si l'on attend | Hypothèse retenue | Si le client répond autrement | Story · ADR |
|---|---|---|---|---|---|
| Q-39 Export des anomalies | La maquette 24 prévoit « Exporter » ; l'écran pagine les anomalies, sans export. Le socle a un CSV neutralisé (`FichierTableur`) et l'annotation `@ExportDonnees` des exports | La conseillère recopie la liste à la main pour la joindre au suivi d'un contrat | **CSV** du socle, **mêmes filtres et même portée** que la liste (toutes les pages) ; contexte en tête (filtres, nombres, détecteurs indisponibles) ; une ligne par anomalie avec ses facteurs, ses analyses faussées et sa clé ; auteurs réduits à leurs rôles ; plus de 5 000 anomalies : refus (422) ; export consigné au journal des accès | Autres colonnes : la liste des colonnes du rendu ; XLSX : `FichierTableur.xlsx`, une route de plus ; autre borne : une constante | VF-83 · aucun ADR (patron des exports de VF-24 et VF-41, [ADR 0196](../adr/0196-detection-des-acces-anormaux-par-le-journal-des-acces.md)) |
| Q-38 Conservation du journal des saisies | `audit.trace_saisie` est en ajout seul et n'est jamais purgée ; elle nomme l'auteur par son sujet | Le journal croît sans fin et garde un renseignement personnel sans échéance (ENF-05) | Catégorie de rétention **`JOURNAL_SAISIES`** (famille AUDIT) : **730 jours par défaut**, de 365 à 3 650 jours fixés par le tenant dans l'écran de la rétention ; détruite par la purge planifiée, ou archivée si le tenant fixe une durée d'archivage | Autre défaut ou autres bornes : une ligne de `CategorieRetention` et le libellé qui cite le défaut ; aucune échéance par défaut : retirer le défaut (purge seulement sur durée fixée) ; archivage obligatoire : famille protégée | VF-83 · aucun ADR (patron d'[ADR 0184](../adr/0184-conservation-et-compteur-des-avis-d-alertes.md)) |

## Coût au bottin et sur la fiche (VF-88)

La maquette 06 place le coût par portion au bottin « au site du sélecteur » et le coût du lot à la mise à l'échelle, sans dire
quel site ni quelle date des prix, ni comment chiffrer un gabarit dans une liste.

| Sujet | Constat dans le code | Risque si l'on attend | Hypothèse retenue | Si le client répond autrement | Story · ADR |
|---|---|---|---|---|---|
| Site et date des prix | Le coût dépend des fournisseurs du site (EF-10) ; l'écran 07 choisit le site et la date | Aucun coût au bottin ni sur la fiche (écart d'EF-08) | **Site choisi** par une liste du bottin et de la fiche, porté dans l'adresse (`?site=`) ; **prix du jour** de l'horloge ; aucun site par défaut (rien n'est demandé au coût) | Site par défaut (le site de rattachement de la personne) : une préférence de session ; date des prix au bottin : un paramètre `date` déjà accepté par les routes | VF-88 · aucun ADR (ADR 0116) |
| Gabarit dans une liste | Le coût d'un gabarit dépend de la variante servie (EF-02) | Un coût unique laisserait croire qu'il est fixe | **Coût de la composition prévue** et intervalle « **Variable** » au bottin ; sur la fiche, le coût suit la variante choisie et l'intervalle de la variante lue est écrit après « Variable » | Fourchette min–max des variantes : combinatoire bornée à calculer, une route de plus | VF-88 · aucun ADR (ADR 0115) |
| Devise des bornes des intervalles | Les bornes (écran 07, VF-06) se saisissaient en « $ par portion » | Un tenant tenu dans une autre devise lirait des bornes en dollars | Coûts **et** bornes s'expriment dans la **devise de tenue** : chaque réponse la porte (`devise`) ; la saisie des bornes dit « par portion », sans symbole figé | Bornes dans une autre devise que la tenue : une devise par borne, à saisir | VF-88 · aucun ADR |

## Coûts des menus (VF-89)

EF-11 demande le coût prévisionnel de ce qui est servi ; l'appel ne dit ni comment un menu retient la variante d'un gabarit, ni
comment partager le coût d'un repas qui offre plusieurs choix.

| Sujet | Constat dans le code | Risque si l'on attend | Hypothèse retenue | Si le client répond autrement | Story · ADR |
|---|---|---|---|---|---|
| Variante servie | Le menu chiffrait la composition prévue d'un gabarit ; la variante n'existait que sur la fiche (VF-88) | Le coût d'un cycle au tofu est celui du poulet | La variante est **une donnée du repas du cycle** (rang → denrée), validée contre la version active et tracée ; elle survit à une recommandation ou à un scénario pour les mets restés au repas | Variante par jour de service plutôt que par repas du cycle : une clé de plus sur la même donnée | VF-89 · [ADR 0204](../adr/0204-variante-servie-et-cout-par-convive-pondere-par-la-popularite.md) |
| Pondération du coût par convive | Parts égales entre les choix (ADR 0121) ; popularité observée connue depuis VF-17 | Un plat cher et peu pris pèse comme un plat pris par tous | **Stratégie du tenant** : `parts-egales` par défaut, `popularite-observee` sur demande ; **repli publié** sur les parts égales pour un repas non estimé, ou dont un choix n'a pas de type, ou qui n'offre qu'un type | Pondération par les effectifs prévus ou les quantités (VF-18) : une stratégie de plus au registre | VF-89 · ADR 0204 |
| Part d'un mets sans coût | Un mets sans version active ou dont la variante n'est plus prévue n'a pas de coût | Le compter à 0 $ sous-estime le repas sans le dire | Sa part **n'est jamais redistribuée** aux autres choix : le montant est un minimum (« au moins »), le mets est nommé avec sa cause | Redistribuer la part aux mets chiffrés : un changement de la politique, publié dans ses facteurs | VF-89 · ADR 0204 |
| Coûts par plat dans la grille | La maquette 09 prévoit la case sans dire quand elle est cochée | Sans valeur par défaut, l'écran large reste vide d'information | Case offerte aux porteurs de `cout.lire` ; **cochée d'office à 1 680 px** et plus, décochable ; sous 1 680 px, décochée | Autre seuil, ou préférence mémorisée par personne : une constante, ou une préférence de session | VF-89 · aucun ADR |
| Devise du coût prévisionnel | La carte « Coût prévisionnel » (VF-08) et le coût par plat (VF-89) formatent en dollars canadiens ; la réponse du coût prévisionnel ne porte pas la devise de tenue, que `cout` publie déjà (`DeviseCout`, VF-88) | Un tenant tenu dans une autre devise lit ses coûts de menu en dollars | **Dette consignée** : la grille et la carte restent en CAD comme la carte de VF-08 ; correction proposée : publier `devise` dans la réponse du coût prévisionnel (lue par le port de `cout`) et formater par `formaterMontant` | — | VF-89 · aucun ADR (ADR 0172) |
| Production et besoins | Besoins en denrées (VF-09) et fiche de production lisent la composition prévue | Un menu servi au tofu commande du poulet | **Hors périmètre** de VF-89 : suite proposée, par le même port `recette.VariantesServies` | — | VF-89 · ADR 0204 (conséquences) |

## Suite de l'audit du 24 décembre : réception complète (VF-91)

La réception d'une livraison partielle, le lieu de stockage, la substitution par une autre denrée et la photo de non-conformité
(EF-39, EF-41) sont livrés sur trois hypothèses que l'appel ne tranche pas.

| Question | Constat dans le code | Risque si l'on attend | Hypothèse retenue | Si le client répond autrement | Story · ADR |
|---|---|---|---|---|---|
| Lieu de stockage d'un article sans lot | Un lot d'inventaire doit rester identifiable par sa péremption ou son numéro de lot (contrainte `lot_identifiable_ck`, ADR 0132) | Le chef ne peut pas ranger au quai ; ou deux lots indiscernables au même lieu | Le lieu choisi au constat **exige une péremption ou un numéro de lot** ; sinon refus sous le champ (`lieu-sans-lot`) ; sans lieu, le constat reste admis comme avant | Lieu sans lot permis : lever la règle du constat et la contrainte `constat_reception_lieu_ck`, et identifier le lot par son lieu (ADR 0132 à revoir) | VF-91 · [ADR 0203](../adr/0203-reception-par-livraison-reliquat-substitut-et-photo-de-non-conformite.md) |
| Engagement d'une commande dont le reliquat est attendu | L'engagement budgétaire tombe à zéro à l'attestation de la réception (ADR 0160) | Un reliquat attendu cesse d'être engagé jusqu'à sa réception | L'engagement tombe à la **première** attestation, comme avant ; la réception suivante produit son compte à payer | Engagement du reliquat : un événement « reliquat attendu » publié à l'attestation et un abonné de la finance qui réengage la part restante | VF-91 · [ADR 0203](../adr/0203-reception-par-livraison-reliquat-substitut-et-photo-de-non-conformite.md), [ADR 0160](../adr/0160-journal-budgetaire-abonnes-apres-validation-et-previsionnel-calcule.md) |
| Substitut d'une denrée déjà attendue | L'inventaire n'admet qu'un mouvement par denrée et par origine (`mouvement_origine_uk`) : une seconde entrée de la même denrée pour la même réception serait ignorée comme rejouée | Une quantité reçue disparaît de l'inventaire sans erreur | Le substitut **ne peut être une denrée attendue ailleurs dans la réception, ni une denrée déjà substituée à un autre article** : refus 409 `substitut-deja-attendu` ; le surplus d'une denrée commandée se constate sur son article | Substitut d'une denrée attendue admis : regrouper les entrées d'une même denrée à l'attestation (quantités, coût moyen pondéré, lots distincts) | VF-91 · [ADR 0203](../adr/0203-reception-par-livraison-reliquat-substitut-et-photo-de-non-conformite.md) |

## Versions, retours et règles figées (VF-90)

EF-18 et EF-27 demandent de réviser un menu et de tracer chaque modification ; EF-20 à EF-22 demandent des règles de composition
paramétrables. L'appel ne dit ni comment réviser un cycle approuvé, ni sur quelles règles contrôler un cycle déjà validé.

| Sujet | Constat dans le code | Risque si l'on attend | Hypothèse retenue | Si le client répond autrement | Story · ADR |
|---|---|---|---|---|---|
| Révision d'un cycle approuvé | Un cycle approuvé ne changeait plus ; il fallait le recréer | Révision sans lien ni trace | **Nouvelle version** : nouveau cycle lié au précédent, une seule par cycle ; la précédente reste approuvée jusqu'à l'approbation de la suivante, qui la fait passer à « remplacé » | Rouvrir le cycle approuvé : une transition de plus, la lignée devient inutile | VF-90 · [ADR 0205](../adr/0205-nouvelle-version-d-un-cycle-approuve-et-regles-figees-a-l-approbation.md) |
| Portée d'une règle | Les règles visaient tous les sites du tenant | La règle d'un camp éloigné s'applique à la cafétéria | **Un seul** type de site par règle, facultatif (sans portée : tous les sites) | Plusieurs types par règle : une table de portée à la place de la colonne | VF-90 · ADR 0205 |
| Cycle approuvé avant VF-90 | Aucun instantané de règles n'existe pour lui | Le contrôler sur un instantané vide le dirait conforme à tort | Il est contrôlé selon les **règles actives** ; l'écran le dit | Figer rétroactivement les règles actives au déploiement : une migration de données | VF-90 · ADR 0205 |
| Commentaires du retour | La maquette 09 montre un commentaire dans la cellule, sans dire combien de temps il reste | Des commentaires périmés après correction | Les commentaires par cellule sont **effacés à la soumission suivante** ; le journal des décisions garde le commentaire général | Garder l'historique des retours par cellule : une table datée de plus | VF-90 · aucun ADR |
| Motif d'un écart à une recommandation | EF-27 demande le motif d'un changement ; rien ne disait quels mets venaient d'une recommandation | Un écart à la recommandation sans explication | Le mets placé par une recommandation acceptée est « recommandé » pour son repas ; l'**écarter** exige un motif, tracé avec les mets écartés ; un scénario appliqué ne marque rien | Exiger le motif pour toute modification : un invariant plus large du même domaine | VF-90 · aucun ADR |
| « Préparée par » des commandes | Les commandes d'approvisionnement affichent encore le sujet | Écran moins lisible | **Dette** renvoyée à VF-91 (même écran modifié par VF-91 : conflit évité) ; le port `AnnuaireAuteurs` suffit | — | VF-90 · aucun ADR |

## Pertes par cause et prestataire à la date du fait (VF-98)

EF-50 demande d'**analyser** les causes de pertes ; EF-14 de consolider les coûts par prestataire. L'appel ne dit ni quel
classement d'une perte corrigée compte, ni à qui vont les faits d'une période où le prestataire change (Q-34).

| Sujet | Constat dans le code | Risque si l'on attend | Hypothèse retenue | Si le client répond autrement | Story · ADR |
|---|---|---|---|---|---|
| « Analyser » les causes | Les pertes portent une catégorie et une cause du tenant (VF-13) ; le rapport des pertes ne les regroupait pas | EF-50 n'est servie qu'à moitié | L'analyse est le **rapport des pertes consolidé par cause ou par catégorie** (axes `CAUSE`, `CATEGORIE`), comparable entre deux périodes et exportable ; pas de filtre « une seule cause » ni de croisement cause × catégorie | Filtre par cause, ou tableau croisé : un paramètre de plus au même rapport | VF-98 · [ADR 0207](../adr/0207-faits-des-rapports-attribues-au-prestataire-en-vigueur-a-leur-date.md) |
| Cause d'une perte corrigée | Une correction remplace la perte (ADR 0125) et porte sa propre catégorie et sa propre cause | Valeur comptée sous l'ancienne cause | La **cause et la catégorie de l'écriture en vigueur** (la correction) comptent | Classement d'origine : lire celui de la perte corrigée | VF-98 · ADR 0207 |
| Prestataire d'un fait | Le rapport prenait le prestataire du jour de référence (ADR 0128) ; l'ADR 0173 a décidé la date du fait sans la livrer | Une période partagée va entière au dernier prestataire | Le prestataire **en vigueur à la date du fait** ; valeur d'inventaire : au jour de référence ; jours sans prestataire : « Sans prestataire » ; coût de revient du jour de référence de la période entière | Au dernier prestataire de la période : une tranche par période | VF-98 · ADR 0207 |
| Ce qu'un prestataire lit sur un site partagé | Tous les rapports lui montraient les faits de son prédécesseur | Fuite entre organisations (ENF-24) | Seulement les faits des **jours où son organisation dessert le site** (affectations datées), dans les rapports, exports, évolution et indicateurs de coût | Site entier visible : part `SiteEntier` pour les rapports seulement | VF-98 · ADR 0207, [ADR 0195](../adr/0195-portee-publie-le-prestataire-rattache-part-du-budget.md) |
| Plafond de tranches | Une tranche coûte une lecture par source | Rapport annuel trop lent si chaque site change à une date différente | Au plus **48 tranches par période**, sinon 422 `pilotage.rapport.trop-vaste` | Plafond relevé si le tir JMeter le permet ; traitement différé sinon | VF-98 · ADR 0207 |

## Ce qui reste à confirmer avec le client

Les questions Q-06, Q-30, Q-31, Q-33, Q-34, Q-38 et Q-39 restent ouvertes dans le fichier des questions. La réponse du client **confirme ou
règle** chaque hypothèse ; elle ne la bloque plus. Chaque ADR décrit, dans ses conséquences, la donnée ou l'adaptateur à
changer.
