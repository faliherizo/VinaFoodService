import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useReferencesInventaire, useSyntheseSite, useValeursSites } from "../../application/cas-utilisation/useInventaire";
import type { PositionDenree, ReferencesInventaire } from "../../domaine/modele/Inventaire";
import { CarteValeursSites } from "../composant/CarteValeursSites";
import { ChoixSite } from "../composant/ChoixSite";
import { ErreurLecture } from "../composant/ErreurLecture";
import { IndicateursSite } from "../composant/IndicateursSite";
import { Onglets } from "../composant/Onglets";
import { PanneauBilan } from "../composant/PanneauBilan";
import { PanneauLots } from "../composant/PanneauLots";
import { PanneauMouvements } from "../composant/PanneauMouvements";
import { PanneauPositions } from "../composant/PanneauPositions";
import { ModaleAjustement } from "../modale/ModaleAjustement";
import { ModaleLot } from "../modale/ModaleLot";
import { ModaleParametres } from "../modale/ModaleParametres";

interface Proprietes {
  /** `inventaire.ecrire` : ajustements motivés proposés (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
  /** `inventaire.configurer` : paramètres du tenant (seuil d'écart, comptage à l'aveugle). */
  readonly peutConfigurer: boolean;
}

type Modale = { readonly nature: "ajustement" | "lot"; readonly positions: readonly PositionDenree[] } | { readonly nature: "parametres" };

const AUCUNE_REFERENCE: ReferencesInventaire = { motifs: [], periodicites: [], unites: [] };

interface ProprietesSite {
  readonly siteId: string;
  readonly references: ReferencesInventaire;
  readonly peutEcrire: boolean;
  readonly onModale: (modale: Modale) => void;
}

/** Inventaire d'un site : indicateurs, puis onglets « Par denrée », « Lots et péremption », « Mouvements » et « Bilan ». */
function InventaireDuSite({ siteId, references, peutEcrire, onModale }: ProprietesSite) {
  const { t } = useTranslation();
  const synthese = useSyntheseSite(siteId);
  if (synthese.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (synthese.isError) return <ErreurLecture erreur={synthese.error} />;
  return (
    <>
      <IndicateursSite synthese={synthese.data} />
      <p><Link to={`/site/prises-inventaire?site=${encodeURIComponent(siteId)}`}>{t("inventaire.versPrises")}</Link></p>
      <Onglets libelle={t("inventaire.onglets")} onglets={[
        { cle: "denrees", libelle: t("inventaire.onglet.denrees"),
          contenu: <PanneauPositions siteId={siteId} references={references} peutEcrire={peutEcrire}
            onAjuster={(positions) => onModale({ nature: "ajustement", positions })}
            onInscrireLot={(positions) => onModale({ nature: "lot", positions })} /> },
        { cle: "lots", libelle: t("inventaire.onglet.lots"), contenu: <PanneauLots siteId={siteId} unites={references.unites} /> },
        { cle: "mouvements", libelle: t("inventaire.onglet.mouvements"), contenu: <PanneauMouvements siteId={siteId} references={references} /> },
        { cle: "bilan", libelle: t("inventaire.onglet.bilan"), contenu: <PanneauBilan siteId={siteId} unites={references.unites} /> },
      ]} />
    </>
  );
}

/** Modale ouverte par la page : ajustement d'une denrée de la page affichée, ou paramètres du tenant. */
function ModaleOuverte({ modale, siteId, references, onFermer }: { readonly modale: Modale | null; readonly siteId: string;
  readonly references: ReferencesInventaire; readonly onFermer: () => void }) {
  if (modale === null) return null;
  if (modale.nature === "parametres") return <ModaleParametres onFermer={onFermer} />;
  if (modale.nature === "lot") return <ModaleLot siteId={siteId} positions={modale.positions} references={references} onFermer={onFermer} />;
  return <ModaleAjustement siteId={siteId} positions={modale.positions} references={references} onFermer={onFermer} />;
}

/** Inventaire des sites (VF-11, VF-12 ; EF-31, EF-33 à EF-35 ; maquette 14) : valeur par site, théorique, lots, journal, bilan. */
export function PageInventaire({ peutEcrire, peutConfigurer }: Proprietes) {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const siteId = parametres.get("site") ?? "";
  const [modale, setModale] = useState<Modale | null>(null);
  const valeurs = useValeursSites();
  const references = useReferencesInventaire().data ?? AUCUNE_REFERENCE;
  return (
    <main>
      <h1>{t("inventaire.titre")}</h1>
      <p>{t("inventaire.explication")}</p>
      {valeurs.isError && <AlerteErreur erreur={valeurs.error} />}
      <div className="barre-inventaire">
        <ChoixSite sites={valeurs.data ?? []} siteId={siteId} onChoisir={(id) => setParametres(id === "" ? {} : { site: id })} />
        {peutConfigurer && <button type="button" onClick={() => setModale({ nature: "parametres" })}>{t("inventaire.parametres.ouvrir")}</button>}
      </div>
      {siteId === "" ? <p>{t("inventaire.invitationSite")}</p>
        : <InventaireDuSite key={siteId} siteId={siteId} references={references} peutEcrire={peutEcrire}
          onModale={setModale} />}
      {valeurs.data !== undefined && <CarteValeursSites valeurs={valeurs.data} />}
      <ModaleOuverte modale={modale} siteId={siteId} references={references} onFermer={() => setModale(null)} />
    </main>
  );
}
