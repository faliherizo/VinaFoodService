import { useEffect, useRef, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useSites } from "../../application/cas-utilisation/useContingents";
import { useParametresPrevision, usePrevision, useTypesPrevision } from "../../application/cas-utilisation/usePrevisionPresences";
import { useParametresQuantites } from "../../application/cas-utilisation/useQuantites";
import type { Site } from "../../domaine/modele/Contingent";
import type { LignePrevision, PeriodeSite, TypesPrevision } from "../../domaine/modele/Prevision";
import type { QuantiteRecommandee } from "../../domaine/modele/Quantites";
import { decalerJour, JOURS_PAR_DEFAUT, jourCivil, tousLesTypes } from "../../domaine/regle/prevision";
import { SectionQuantites, type RepasChoisi } from "../composant/SectionQuantites";
import { TableauPrevisions } from "../composant/TableauPrevisions";
import { ModaleFacteurs } from "../modale/ModaleFacteurs";
import { ModaleParametresPrevision } from "../modale/ModaleParametresPrevision";
import { ModaleParametresQuantites } from "../modale/ModaleParametresQuantites";
import { ModalePourquoi } from "../modale/ModalePourquoi";
import { ModalePourquoiQuantite } from "../modale/ModalePourquoiQuantite";
import { ModaleSaisieReel } from "../modale/ModaleSaisieReel";

type Modale =
  | { readonly nature: "pourquoi"; readonly ligne: LignePrevision }
  | { readonly nature: "saisie" }
  | { readonly nature: "facteurs" }
  | { readonly nature: "parametres" }
  | { readonly nature: "pourquoi-quantite"; readonly nomMets: string; readonly quantite: QuantiteRecommandee }
  | { readonly nature: "parametres-quantites" };

interface Droits {
  /** `prevision.presences.saisir` : saisie du réel proposée (le serveur refuse de toute façon). */
  readonly peutSaisir: boolean;
  /** `prevision.ecrire` : déclaration et retrait des facteurs proposés. */
  readonly peutEcrire: boolean;
  /** `prevision.parametrer` : remplacement des stratégies (présences, quantités) proposé. */
  readonly peutParametrer: boolean;
}

const TYPES_VIDES: TypesPrevision = { repas: [], travaux: [], evenements: [] };

function nomDuSite(sites: readonly Site[], id: string): string {
  const site = sites.find((candidat) => candidat.id === id);
  return site === undefined ? id : `${site.code} — ${site.nom}`;
}

function ModaleParametresCourante({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const parametres = useParametresPrevision();
  if (parametres.isSuccess) return <ModaleParametresPrevision parametres={parametres.data} onFermer={onFermer} />;
  return (
    <ModaleDialogue titre={t("previsions.parametres.titre")} onFermer={onFermer}>
      {parametres.isError ? <AlerteErreur erreur={parametres.error} /> : <p role="status">{t("commun.chargement")}</p>}
    </ModaleDialogue>
  );
}

function ModaleParametresQuantitesCourante({ onFermer }: { readonly onFermer: () => void }) {
  const { t } = useTranslation();
  const parametres = useParametresQuantites();
  if (parametres.isSuccess) return <ModaleParametresQuantites parametres={parametres.data} onFermer={onFermer} />;
  return (
    <ModaleDialogue titre={t("quantites.parametres.titre")} onFermer={onFermer}>
      {parametres.isError ? <AlerteErreur erreur={parametres.error} /> : <p role="status">{t("commun.chargement")}</p>}
    </ModaleDialogue>
  );
}

interface ProprietesModale {
  readonly modale: Modale;
  readonly periode: PeriodeSite;
  readonly sites: readonly Site[];
  readonly types: TypesPrevision;
  readonly droits: Droits;
  readonly onFermer: () => void;
}

/** Une seule modale montée à la fois ; la démonter la ferme. */
function ModaleCourante({ modale, periode, sites, types, droits, onFermer }: ProprietesModale) {
  const nomSite = nomDuSite(sites, periode.siteId);
  switch (modale.nature) {
    case "pourquoi":
      return <ModalePourquoi ligne={modale.ligne} types={tousLesTypes(types)} repas={types.repas} onFermer={onFermer} />;
    case "saisie":
      return <ModaleSaisieReel siteId={periode.siteId} nomSite={nomSite} jour={decalerJour(jourCivil(new Date()), -1)}
        repas={types.repas} onFermer={onFermer} />;
    case "facteurs":
      return <ModaleFacteurs periode={periode} nomSite={nomSite} types={types} peutEcrire={droits.peutEcrire} onFermer={onFermer} />;
    case "parametres":
      return <ModaleParametresCourante onFermer={onFermer} />;
    case "pourquoi-quantite":
      return <ModalePourquoiQuantite nomMets={modale.nomMets} quantite={modale.quantite} onFermer={onFermer} />;
    case "parametres-quantites":
      return <ModaleParametresQuantitesCourante onFermer={onFermer} />;
  }
}

interface ProprietesResultat {
  readonly periode: PeriodeSite;
  readonly types: TypesPrevision;
  readonly onPourquoi: (ligne: LignePrevision) => void;
  readonly onQuantites: (ligne: LignePrevision) => void;
}

/** États de la prévision : aucun site choisi, chargement, erreur annoncée, aucun type de repas désigné, tableau. */
function ResultatPrevision({ periode, types, onPourquoi, onQuantites }: ProprietesResultat) {
  const { t } = useTranslation();
  const prevision = usePrevision(periode);
  if (periode.siteId === "") return <p>{t("previsions.choisirSite")}</p>;
  if (prevision.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (prevision.isError) return <AlerteErreur erreur={prevision.error} />;
  return (
    <>
      <p>{t("previsions.sousTitre", { strategie: t(`previsions.strategie.${prevision.data.strategie}`), version: prevision.data.version })}</p>
      {!prevision.data.typesRepasDesignes ? <p>{t("previsions.aucunTypeRepas")}</p>
        : <TableauPrevisions lignes={prevision.data.lignes} repas={types.repas} onPourquoi={onPourquoi}
          onQuantites={onQuantites} />}
    </>
  );
}

interface ProprietesFiltres {
  readonly periode: PeriodeSite;
  readonly sites: readonly Site[];
  readonly onAfficher: (periode: PeriodeSite) => void;
}

function FiltresPrevision({ periode, sites, onAfficher }: ProprietesFiltres) {
  const { t } = useTranslation();
  const afficher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    onAfficher({ siteId: valeurDuChamp(donnees, "siteId"), du: valeurDuChamp(donnees, "du") || periode.du,
      au: valeurDuChamp(donnees, "au") || periode.au });
  };
  const options = sites.filter((site) => site.estActif).map((site) => ({ valeur: site.id, libelle: `${site.code} — ${site.nom}` }));
  return (
    <form onSubmit={afficher} noValidate aria-label={t("previsions.filtres")} className="filtres">
      <ChampSelection key={options.length} libelle={t("previsions.site")} nom="siteId" options={options} optionVide={t("previsions.choisir")}
        valeurInitiale={periode.siteId} erreur={null} />
      <ChampFormulaire libelle={t("previsions.du")} nom="du" type="date" valeurInitiale={periode.du} erreur={null} />
      <ChampFormulaire libelle={t("previsions.au")} nom="au" type="date" valeurInitiale={periode.au} erreur={null} />
      <button type="submit">{t("previsions.afficher")}</button>
    </form>
  );
}

interface ProprietesCommandes {
  readonly droits: Droits;
  readonly siteChoisi: boolean;
  readonly onOuvrir: (modale: Modale) => void;
}

/** Commandes de l'écran, proposées selon la permission (le serveur refuse de toute façon). */
function CommandesPrevision({ droits, siteChoisi, onOuvrir }: ProprietesCommandes) {
  const { t } = useTranslation();
  return (
    <div className="actions">
      {droits.peutSaisir && siteChoisi && (
        <button type="button" onClick={() => onOuvrir({ nature: "saisie" })}>{t("previsions.saisirReel")}</button>
      )}
      {siteChoisi && <button type="button" onClick={() => onOuvrir({ nature: "facteurs" })}>{t("previsions.facteursCommande")}</button>}
      {droits.peutParametrer && (
        <button type="button" onClick={() => onOuvrir({ nature: "parametres" })}>{t("previsions.parametresCommande")}</button>
      )}
      {droits.peutParametrer && (
        <button type="button" onClick={() => onOuvrir({ nature: "parametres-quantites" })}>{t("quantites.parametresCommande")}</button>
      )}
    </div>
  );
}

/** Ramène le focus sur la commande qui a ouvert la modale, une fois celle-ci fermée (WCAG 2.4.3). */
function useRetourFocus(ouverte: boolean): () => void {
  const origine = useRef<HTMLElement | null>(null);
  useEffect(() => {
    if (!ouverte) origine.current?.focus();
  }, [ouverte]);
  return () => {
    origine.current = document.activeElement instanceof HTMLElement ? document.activeElement : null;
  };
}

/** Prévisions de présence par site et par repas, expliquées (VF-16, EF-55, ADR 0104). */
export function PagePrevisions(droits: Droits) {
  const { t } = useTranslation();
  const [periode, setPeriode] = useState<PeriodeSite>(() => {
    const aujourdhui = jourCivil(new Date());
    return { siteId: "", du: aujourdhui, au: decalerJour(aujourdhui, JOURS_PAR_DEFAUT - 1) };
  });
  const [modale, setModale] = useState<Modale | null>(null);
  const [repasChoisi, setRepasChoisi] = useState<RepasChoisi | null>(null);
  const retenirOrigine = useRetourFocus(modale !== null);
  const sites = useSites().data ?? [];
  const types = useTypesPrevision().data ?? TYPES_VIDES;
  const ouvrir = (choisie: Modale) => {
    retenirOrigine();
    setModale(choisie);
  };
  const siteChoisi = periode.siteId !== "";
  const afficher = (choisie: PeriodeSite) => {
    setPeriode(choisie);
    setRepasChoisi(null);
  };
  return (
    <main>
      <h1>{t("previsions.titre")}</h1>
      <p>{t("previsions.explication")}</p>
      <FiltresPrevision periode={periode} sites={sites} onAfficher={afficher} />
      <CommandesPrevision droits={droits} siteChoisi={siteChoisi} onOuvrir={ouvrir} />
      <ResultatPrevision periode={periode} types={types} onPourquoi={(ligne) => ouvrir({ nature: "pourquoi", ligne })}
        onQuantites={(ligne) => setRepasChoisi({ siteId: periode.siteId, jour: ligne.jour, typeRepasId: ligne.typeRepasId })} />
      {repasChoisi !== null && (
        <SectionQuantites repas={repasChoisi} typesRepas={types.repas}
          onPourquoi={(nomMets, quantite) => ouvrir({ nature: "pourquoi-quantite", nomMets, quantite })} />
      )}
      {modale !== null && (
        <ModaleCourante modale={modale} periode={periode} sites={sites} types={types} droits={droits} onFermer={() => setModale(null)} />
      )}
    </main>
  );
}
