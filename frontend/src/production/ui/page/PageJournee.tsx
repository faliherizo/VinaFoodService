import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import {
  useEnregistrerProduction, useJournee, useRecommandation, useReferencesProduction, useSitesProduction,
} from "../../application/cas-utilisation/useProduction";
import type { JourneeProduction, Mets, ReferencesProduction, SaisieLigneProduction } from "../../domaine/modele/Production";
import type { RecommandationRepas } from "../../domaine/modele/Recommandation";
import { enVigueur, jourCivil, libelleReference, lignesDuRepas, versSaisie } from "../../domaine/regle/production";
import { preRemplir, preRemplissageUtile, recettesDemandees, type MetsQuantifie } from "../../domaine/regle/recommandation";
import { CarteAUtiliser } from "../composant/CarteAUtiliser";
import { CartePresencesPrevues } from "../composant/CartePresencesPrevues";
import { ChoixSiteJour } from "../composant/ChoixSiteJour";
import { OngletsControles } from "../composant/OngletsControles";
import { TableauProduction } from "../composant/TableauProduction";
import { ModaleAjoutMets } from "../modale/ModaleAjoutMets";
import { ModaleParametresProduction } from "../modale/ModaleParametresProduction";
import { ModalePourquoiRecommande } from "../modale/ModalePourquoiRecommande";

export interface DroitsJournee {
  /** `production.enregistrer` : saisie de la production, des surplus et des pertes proposée. */
  readonly peutEnregistrer: boolean;
  /** `production.parametrer` : seuil d'écart et durée de conservation des surplus. */
  readonly peutParametrer: boolean;
  /** `recette.lire` : lien vers la fiche de chaque recette. */
  readonly peutLireRecettes: boolean;
  /** `prevision.lire` : quantités recommandées (VF-18) et lien vers la saisie des présences réelles. */
  readonly peutLirePrevisions: boolean;
}

/** Ramène le focus sur la commande qui a ouvert la modale, une fois celle-ci fermée (WCAG 2.4.3). */
function useRetourFocus(ouverte: boolean): (commande: HTMLElement) => void {
  const origine = useRef<HTMLElement | null>(null);
  useEffect(() => {
    if (!ouverte) origine.current?.focus();
  }, [ouverte]);
  return (commande) => {
    origine.current = commande;
  };
}

interface ProprietesRepas {
  readonly siteId: string;
  readonly typeRepasId: string;
  readonly repas: string;
  readonly journee: JourneeProduction;
  readonly droits: DroitsJournee;
}

interface ProprietesCommandes {
  readonly repas: string;
  readonly peutEnregistrer: boolean;
  /** Pré-remplissage proposé s'il change quelque chose ; `null` sinon. */
  readonly onPreRemplir: (() => void) | null;
  readonly onAjouter: (commande: HTMLElement) => void;
  readonly onEnregistrer: () => void;
}

/** Commandes de la production : pré-remplir avec le recommandé (VF-18), ajouter un mets, enregistrer d'un seul envoi. */
function CommandesProduction({ repas, peutEnregistrer, onPreRemplir, onAjouter, onEnregistrer }: ProprietesCommandes) {
  const { t } = useTranslation();
  return (
    <div className="actions colonne">
      {onPreRemplir !== null && <button type="button" onClick={onPreRemplir}>{t("production.recommande.preRemplir")}</button>}
      <button type="button" onClick={(evenement) => onAjouter(evenement.currentTarget)}>{t("production.journee.ajouterMets")}</button>
      <button type="button" className="principal pleine-largeur" disabled={!peutEnregistrer} onClick={onEnregistrer}>
        {t("production.journee.enregistrer", { repas })}
      </button>
    </div>
  );
}

type ModaleRepas = { readonly nature: "ajout" } | { readonly nature: "pourquoi"; readonly nomMets: string; readonly mets: MetsQuantifie };

interface ProprietesModales {
  readonly modale: ModaleRepas | null;
  readonly repas: string;
  readonly lignes: readonly SaisieLigneProduction[];
  readonly onAjouter: (mets: Mets) => void;
  readonly onFermer: () => void;
}

/** Une seule modale montée à la fois : ajout d'un mets, ou explication d'une quantité recommandée. */
function ModaleDuRepas({ modale, repas, lignes, onAjouter, onFermer }: ProprietesModales) {
  if (modale === null) return null;
  if (modale.nature === "ajout") {
    return <ModaleAjoutMets repas={repas} dejaChoisis={lignes.map((ligne) => ligne.recetteId)} onAjouter={onAjouter} onFermer={onFermer} />;
  }
  return <ModalePourquoiRecommande nomMets={modale.nomMets} quantite={modale.mets.quantite} onFermer={onFermer} />;
}

/** Recommandation du repas pour les mets planifiés, lue seulement avec la permission de lire les prévisions. */
function useRecommandationDuRepas(proprietes: ProprietesRepas, lignes: readonly SaisieLigneProduction[]) {
  const permise = proprietes.droits.peutLirePrevisions;
  const lecture = useRecommandation({ siteId: proprietes.siteId, jour: proprietes.journee.jour, typeRepasId: proprietes.typeRepasId,
    recettes: recettesDemandees(lignes) }, permise);
  return { lecture, recommandee: permise ? lecture.data ?? null : null };
}

/** Pré-remplissage proposé seulement s'il change quelque chose. */
function preRemplissage(lignes: readonly SaisieLigneProduction[], recommandee: RecommandationRepas | null,
  appliquer: (lignes: readonly SaisieLigneProduction[]) => void): (() => void) | null {
  if (recommandee === null || !preRemplissageUtile(lignes, recommandee)) return null;
  return () => appliquer(preRemplir(lignes, recommandee));
}

/**
 * Production d'un repas : présences prévues et quantités recommandées (VF-18), lignes enregistrées, mets ajoutés, enregistrement
 * d'un seul envoi annoncé (`aria-live`).
 */
function ProductionDuRepas(proprietes: ProprietesRepas) {
  const { siteId, typeRepasId, repas, journee, droits } = proprietes;
  const { t } = useTranslation();
  const enregistrement = useEnregistrerProduction();
  const enregistrees = lignesDuRepas(journee, typeRepasId);
  const [lignes, setLignes] = useState<readonly SaisieLigneProduction[]>(() => enregistrees.map(versSaisie));
  const [modale, setModale] = useState<ModaleRepas | null>(null);
  const retenirOrigine = useRetourFocus(modale !== null);
  const { lecture, recommandee } = useRecommandationDuRepas(proprietes, lignes);
  const changer = (rang: number, champ: keyof SaisieLigneProduction, valeur: string) => {
    setLignes((courantes) => courantes.map((ligne, indice) => (indice === rang ? { ...ligne, [champ]: valeur } : ligne)));
  };
  const ajouter = (mets: Mets) => {
    setLignes((courantes) => [...courantes, { recetteId: mets.id, nomMets: mets.nom, planifiee: "", produite: "", servie: "", motifEcart: "" }]);
    setModale(null);
  };
  return (
    <section aria-labelledby="titre-production">
      <h2 id="titre-production">{t("production.journee.titreRepas", { repas })}</h2>
      {droits.peutLirePrevisions && <CartePresencesPrevues repas={repas} recommandation={lecture} />}
      {enregistrement.isError && <AlerteErreur erreur={enregistrement.error} />}
      <TableauProduction lignes={lignes} enregistrees={enregistrees} seuil={journee.seuilEcartPourcentage} erreur={enregistrement.error}
        peutEnregistrer={droits.peutEnregistrer} peutLireRecettes={droits.peutLireRecettes} onChanger={changer}
        onRetirer={(rang) => setLignes((courantes) => courantes.filter((_ligne, indice) => indice !== rang))} recommandation={recommandee}
        onPourquoi={(nomMets, mets, commande) => { retenirOrigine(commande); setModale({ nature: "pourquoi", nomMets, mets }); }} />
      {droits.peutEnregistrer && (
        <CommandesProduction repas={repas} peutEnregistrer={!enregistrement.isPending && lignes.length > 0}
          onPreRemplir={preRemplissage(lignes, recommandee, setLignes)}
          onAjouter={(commande) => { retenirOrigine(commande); setModale({ nature: "ajout" }); }}
          onEnregistrer={() => enregistrement.mutate({ siteId, jour: journee.jour, typeRepasId, lignes })} />
      )}
      <p role="status">{enregistrement.isSuccess ? t("production.journee.enregistree", { repas }) : ""}</p>
      <ModaleDuRepas modale={modale} repas={repas} lignes={lignes} onAjouter={ajouter} onFermer={() => setModale(null)} />
    </section>
  );
}

interface ProprietesContenu {
  readonly siteId: string;
  readonly jour: string;
  readonly repasChoisi: string;
  readonly references: ReferencesProduction;
  readonly droits: DroitsJournee;
  readonly onRepas: (typeRepasId: string) => void;
}

/** Commandes de fin de service : registres (contexte conservé dans l'adresse) et présences réelles. */
function CommandesFinService({ siteId, jour, typeRepasId, droits }: { readonly siteId: string; readonly jour: string;
  readonly typeRepasId: string; readonly droits: DroitsJournee }) {
  const { t } = useTranslation();
  const contexte = new URLSearchParams({ siteId, jour, repas: typeRepasId });
  return (
    <div className="actions colonne commandes-fin-service">
      {droits.peutEnregistrer && (
        <>
          <Link className="bouton" to={`/site/registres?registre=surplus&${contexte.toString()}`}>{t("production.journee.versSurplus")}</Link>
          <Link className="bouton" to={`/site/registres?registre=pertes&${contexte.toString()}`}>{t("production.journee.versPertes")}</Link>
        </>
      )}
      {droits.peutLirePrevisions && <Link className="bouton" to="/planification/previsions">{t("production.journee.versPresences")}</Link>}
    </div>
  );
}

/** Onglets des types de repas du tenant, production du repas choisi, puis « À utiliser en priorité ». */
function ContenuJournee({ siteId, jour, repasChoisi, references, droits, onRepas }: ProprietesContenu) {
  const { t, i18n } = useTranslation();
  const journee = useJournee(siteId, jour);
  const repas = enVigueur(references.typesRepas);
  const premier = repas[0];
  if (premier === undefined) return <p>{t("production.journee.aucunTypeRepas")}</p>;
  const actif = repas.find((type) => type.id === repasChoisi)?.id ?? premier.id;
  const libelle = libelleReference(references.typesRepas, actif, i18n.language);
  return (
    <div className="disposition-journee">
      <div>
        <OngletsControles libelle={t("production.journee.typesRepas")} actif={actif} onChoisir={onRepas}
          onglets={repas.map((type) => ({ cle: type.id, libelle: libelleReference(references.typesRepas, type.id, i18n.language) }))}>
          {journee.isPending && <p role="status">{t("commun.chargement")}</p>}
          {journee.isError && <AlerteErreur erreur={journee.error} />}
          {journee.data !== undefined && (
            <ProductionDuRepas key={`${siteId}-${jour}-${actif}`} siteId={siteId} typeRepasId={actif}
              repas={libelle} journee={journee.data} droits={droits} />
          )}
        </OngletsControles>
        <CommandesFinService siteId={siteId} jour={jour} typeRepasId={actif} droits={droits} />
      </div>
      <CarteAUtiliser siteId={siteId} jour={jour} />
    </div>
  );
}

/** Références du site choisi : chargement, erreur annoncée, puis la journée. */
function JourneeDuSite(proprietes: Omit<ProprietesContenu, "references">) {
  const { t } = useTranslation();
  const references = useReferencesProduction(proprietes.siteId);
  if (proprietes.siteId === "") return <p>{t("production.choix.choisirSite")}</p>;
  if (references.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (references.isError) return <AlerteErreur erreur={references.error} />;
  return <ContenuJournee {...proprietes} references={references.data} />;
}

/** « Ma journée » du chef (VF-13, EF-45) : production planifiée, produite et servie de chaque repas d'un site, un jour donné. */
export function PageJournee(droits: DroitsJournee) {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const [parametresOuverts, setParametresOuverts] = useState(false);
  const retenirOrigine = useRetourFocus(parametresOuverts);
  const sites = useSitesProduction().data ?? [];
  const siteId = parametres.get("siteId") ?? "";
  const jour = parametres.get("jour") ?? jourCivil(new Date());
  const repas = parametres.get("repas") ?? "";
  const naviguer = (suivants: Readonly<Record<string, string>>) => {
    setParametres(new URLSearchParams({ siteId, jour, repas, ...suivants }));
  };
  return (
    <main>
      <h1>{t("production.journee.titre")}</h1>
      <p>{t("production.journee.explication")}</p>
      <ChoixSiteJour sites={sites} siteId={siteId} jour={jour} onAfficher={(site, choisi) => naviguer({ siteId: site, jour: choisi })} />
      {droits.peutParametrer && (
        <div className="actions">
          <button type="button" onClick={(evenement) => { retenirOrigine(evenement.currentTarget); setParametresOuverts(true); }}>{t("production.parametres.commande")}</button>
        </div>
      )}
      <JourneeDuSite siteId={siteId} jour={jour} repasChoisi={repas} droits={droits} onRepas={(type) => naviguer({ repas: type })} />
      {parametresOuverts && <ModaleParametresProduction onFermer={() => setParametresOuverts(false)} />}
    </main>
  );
}
