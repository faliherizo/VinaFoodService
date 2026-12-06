import { useEffect, useRef, useState, type ReactNode } from "react";
import { useTranslation } from "react-i18next";
import { useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useReferencesProduction, useSitesProduction } from "../../application/cas-utilisation/useProduction";
import type { Perte, ReferencesProduction } from "../../domaine/modele/Production";
import { jourCivil, REGISTRES, registreDemande, type Registre } from "../../domaine/regle/production";
import { ChoixSiteJour } from "../composant/ChoixSiteJour";
import { FormulairePerte } from "../composant/FormulairePerte";
import { FormulaireSurplus } from "../composant/FormulaireSurplus";
import { OngletsControles } from "../composant/OngletsControles";
import { TableauPertes } from "../composant/TableauPertes";
import { TableauSurplus } from "../composant/TableauSurplus";
import { ModaleCorrectionPerte } from "../modale/ModaleCorrectionPerte";

export interface DroitsRegistres {
  /** `production.enregistrer` : saisie des surplus et des pertes, correction des pertes. */
  readonly peutEnregistrer: boolean;
  /**
   * Registre de congélation du site, tenu par le module `inventaire` (VF-12) et composé par l'application ; absent, l'onglet
   * « Congélation » reste affiché mais indisponible.
   */
  readonly registreCongelation?: (siteId: string) => ReactNode;
  /** `menu.lire` : la colonne « Réemploi proposé » lit le réemploi proposé par le menu (VF-19, EF-48). */
  readonly peutLireReemplois?: boolean;
}

interface Contexte {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly references: ReferencesProduction;
  readonly peutEnregistrer: boolean;
  readonly peutLireReemplois: boolean;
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

function RegistreSurplus({ siteId, jour, typeRepasId, references, peutEnregistrer, peutLireReemplois }: Contexte) {
  return (
    <div className="disposition-registre">
      {peutEnregistrer && <FormulaireSurplus siteId={siteId} jour={jour} typeRepasId={typeRepasId} references={references} />}
      <TableauSurplus siteId={siteId} jour={jour} references={references} peutLireReemplois={peutLireReemplois} />
    </div>
  );
}

function RegistrePertes({ siteId, jour, typeRepasId, references, peutEnregistrer }: Contexte) {
  const [aCorriger, setACorriger] = useState<Perte | null>(null);
  const retenirOrigine = useRetourFocus(aCorriger !== null);
  return (
    <div className="disposition-registre">
      {peutEnregistrer && <FormulairePerte siteId={siteId} jour={jour} typeRepasId={typeRepasId} references={references} />}
      <TableauPertes siteId={siteId} jour={jour} references={references} peutEnregistrer={peutEnregistrer}
        onCorriger={(perte, commande) => { retenirOrigine(commande); setACorriger(perte); }} />
      {aCorriger !== null && <ModaleCorrectionPerte perte={aCorriger} references={references} onFermer={() => setACorriger(null)} />}
    </div>
  );
}

interface ProprietesRegistres {
  readonly siteId: string;
  readonly jour: string;
  readonly typeRepasId: string;
  readonly registre: Registre;
  readonly peutEnregistrer: boolean;
  readonly peutLireReemplois: boolean;
  readonly registreCongelation: ((siteId: string) => ReactNode) | undefined;
  readonly onRegistre: (registre: string) => void;
}

function PanneauDuRegistre({ registre, contexte, registreCongelation }: { readonly registre: Registre; readonly contexte: Contexte;
  readonly registreCongelation: ((siteId: string) => ReactNode) | undefined }) {
  if (registre === "congelation" && registreCongelation !== undefined) return <>{registreCongelation(contexte.siteId)}</>;
  return registre === "pertes" ? <RegistrePertes {...contexte} /> : <RegistreSurplus {...contexte} />;
}

/** Onglets Congélation (offerte par l'inventaire), Surplus, Pertes ; le registre choisi vit dans l'adresse. */
function Registres({ siteId, jour, typeRepasId, registre, peutEnregistrer, peutLireReemplois, registreCongelation, onRegistre }:
  ProprietesRegistres) {
  const { t } = useTranslation();
  const references = useReferencesProduction(siteId);
  if (siteId === "") return <p>{t("production.choix.choisirSite")}</p>;
  if (references.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (references.isError) return <AlerteErreur erreur={references.error} />;
  const contexte = { siteId, jour, typeRepasId, references: references.data, peutEnregistrer, peutLireReemplois };
  const onglets = REGISTRES.map((cle) => ({ cle, libelle: t(`production.registres.onglet.${cle}`),
    indisponible: cle === "congelation" && registreCongelation === undefined }));
  return (
    <OngletsControles libelle={t("production.registres.onglets")} onglets={onglets} actif={registre} onChoisir={onRegistre}>
      <PanneauDuRegistre registre={registre} contexte={contexte} registreCongelation={registreCongelation} />
    </OngletsControles>
  );
}

/** « Registres du site » (VF-12, VF-13 ; EF-44 à EF-46, EF-50) : congélation, surplus et pertes en ajout seul. */
export function PageRegistres({ peutEnregistrer, registreCongelation, peutLireReemplois = false }: DroitsRegistres) {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const sites = useSitesProduction().data ?? [];
  const siteId = parametres.get("siteId") ?? "";
  const jour = parametres.get("jour") ?? jourCivil(new Date());
  const repas = parametres.get("repas") ?? "";
  const registre = registreDemande(parametres.get("registre"), registreCongelation !== undefined);
  const naviguer = (suivants: Readonly<Record<string, string>>) => {
    setParametres(new URLSearchParams({ registre, siteId, jour, repas, ...suivants }));
  };
  return (
    <main>
      <h1>{t("production.registres.titre")}</h1>
      <p>{t("production.registres.explication")}</p>
      <ChoixSiteJour sites={sites} siteId={siteId} jour={jour} onAfficher={(site, choisi) => naviguer({ siteId: site, jour: choisi })} />
      {registreCongelation === undefined && <p className="precision">{t("production.registres.congelationIndisponible")}</p>}
      <Registres siteId={siteId} jour={jour} typeRepasId={repas} registre={registre} peutEnregistrer={peutEnregistrer}
        peutLireReemplois={peutLireReemplois} registreCongelation={registreCongelation} onRegistre={(cle) => naviguer({ registre: cle })} />
    </main>
  );
}
