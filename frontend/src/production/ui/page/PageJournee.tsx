import { useEffect, useRef, useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useEnregistrerProduction, useJournee, useReferencesProduction, useSitesProduction } from "../../application/cas-utilisation/useProduction";
import type { JourneeProduction, Mets, ReferencesProduction, SaisieLigneProduction } from "../../domaine/modele/Production";
import { enVigueur, jourCivil, libelleReference, lignesDuRepas, versSaisie } from "../../domaine/regle/production";
import { CarteAUtiliser } from "../composant/CarteAUtiliser";
import { ChoixSiteJour } from "../composant/ChoixSiteJour";
import { OngletsControles } from "../composant/OngletsControles";
import { TableauProduction } from "../composant/TableauProduction";
import { ModaleAjoutMets } from "../modale/ModaleAjoutMets";
import { ModaleParametresProduction } from "../modale/ModaleParametresProduction";

export interface DroitsJournee {
  /** `production.enregistrer` : saisie de la production, des surplus et des pertes proposée. */
  readonly peutEnregistrer: boolean;
  /** `production.parametrer` : seuil d'écart et durée de conservation des surplus. */
  readonly peutParametrer: boolean;
  /** `recette.lire` : lien vers la fiche de chaque recette. */
  readonly peutLireRecettes: boolean;
  /** `prevision.lire` : lien vers la saisie des présences réelles. */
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

/** Production d'un repas : lignes enregistrées, mets ajoutés, enregistrement d'un seul envoi annoncé (`aria-live`). */
function ProductionDuRepas({ siteId, typeRepasId, repas, journee, droits }: ProprietesRepas) {
  const { t } = useTranslation();
  const enregistrement = useEnregistrerProduction();
  const enregistrees = lignesDuRepas(journee, typeRepasId);
  const [lignes, setLignes] = useState<readonly SaisieLigneProduction[]>(() => enregistrees.map(versSaisie));
  const [ajoutOuvert, setAjoutOuvert] = useState(false);
  const retenirOrigine = useRetourFocus(ajoutOuvert);
  const changer = (rang: number, champ: keyof SaisieLigneProduction, valeur: string) => {
    setLignes((courantes) => courantes.map((ligne, indice) => (indice === rang ? { ...ligne, [champ]: valeur } : ligne)));
  };
  const ajouter = (mets: Mets) => {
    setLignes((courantes) => [...courantes, { recetteId: mets.id, nomMets: mets.nom, planifiee: "", produite: "", servie: "", motifEcart: "" }]);
    setAjoutOuvert(false);
  };
  return (
    <section aria-labelledby="titre-production">
      <h2 id="titre-production">{t("production.journee.titreRepas", { repas })}</h2>
      {enregistrement.isError && <AlerteErreur erreur={enregistrement.error} />}
      <TableauProduction lignes={lignes} enregistrees={enregistrees} seuil={journee.seuilEcartPourcentage} erreur={enregistrement.error}
        peutEnregistrer={droits.peutEnregistrer} peutLireRecettes={droits.peutLireRecettes} onChanger={changer}
        onRetirer={(rang) => setLignes((courantes) => courantes.filter((_ligne, indice) => indice !== rang))} />
      {droits.peutEnregistrer && (
        <div className="actions colonne">
          <button type="button" onClick={(evenement) => { retenirOrigine(evenement.currentTarget); setAjoutOuvert(true); }}>{t("production.journee.ajouterMets")}</button>
          <button type="button" className="principal pleine-largeur" disabled={enregistrement.isPending || lignes.length === 0}
            onClick={() => enregistrement.mutate({ siteId, jour: journee.jour, typeRepasId, lignes })}>
            {t("production.journee.enregistrer", { repas })}
          </button>
        </div>
      )}
      <p role="status">{enregistrement.isSuccess ? t("production.journee.enregistree", { repas }) : ""}</p>
      {ajoutOuvert && (
        <ModaleAjoutMets repas={repas} dejaChoisis={lignes.map((ligne) => ligne.recetteId)} onAjouter={ajouter}
          onFermer={() => setAjoutOuvert(false)} />
      )}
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
