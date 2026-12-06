import { useState } from "react";
import { useSearchParams } from "react-router";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import { useLots, useTypesReprise } from "../../application/cas-utilisation/useReprise";
import type { LotReprise } from "../../domaine/modele/Reprise";
import { numeroLot } from "../../domaine/regle/reprise";
import { CarteNouveauLot } from "../composant/CarteNouveauLot";
import { Gabarits } from "../composant/Gabarits";
import { RapportLot } from "../composant/RapportLot";
import { TableauLots } from "../composant/TableauLots";
import { ModaleApplication } from "../modale/ModaleApplication";
import { PageConnecteursFournisseurs } from "./PageConnecteursFournisseurs";
import { Onglets } from "../composant/Onglets";
import { PageConnecteurFinancier } from "./PageConnecteurFinancier";

interface ProprietesReprise {
  /** `integration.reprendre` : dépôt, application et rejeu proposés ; sinon, consultation des lots et des rapports. */
  readonly peutReprendre: boolean;
}

interface Proprietes extends ProprietesReprise {
  /** `integration.connecter` : réglage des connecteurs et des hôtes, tirage, essai et relance proposés. */
  readonly peutConnecter: boolean;
}

interface ProprietesLots extends ProprietesReprise {
  readonly onConsulter: (lot: LotReprise) => void;
}

/** Lots de reprise paginés, du plus récent au plus ancien ; le verdict d'une application est annoncé. */
function SectionLots({ peutReprendre, onConsulter }: ProprietesLots) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const [aAppliquer, setAAppliquer] = useState<LotReprise | null>(null);
  const [applique, setApplique] = useState<LotReprise | null>(null);
  const lots = useLots(page);
  return (
    <section aria-labelledby="titre-lots">
      <h2 id="titre-lots">{t("integration.reprise.lots.titre")}</h2>
      <div role="status" aria-live="polite">
        {applique !== null && <p>{t("integration.reprise.application.resultat", { numero: numeroLot(applique.numero),
          appliquees: applique.lignes.appliquees, inchangees: applique.lignes.inchangees, rejetees: applique.lignes.rejetees })}</p>}
        {lots.isSuccess && <p>{t("integration.reprise.lots.resultats", { count: lots.data.total })}</p>}
      </div>
      {lots.isPending && <p>{t("commun.chargement")}</p>}
      {lots.isError && <AlerteErreur erreur={lots.error} />}
      {lots.isSuccess && lots.data.elements.length > 0 && (
        <>
          <TableauLots lots={lots.data.elements} onConsulter={onConsulter} onAppliquer={peutReprendre ? setAAppliquer : undefined} />
          <Pagination page={lots.data.page} totalPages={lots.data.totalPages} onChanger={setPage} />
        </>
      )}
      {aAppliquer !== null && <ModaleApplication lot={aAppliquer} onApplique={setApplique} onFermer={() => setAAppliquer(null)} />}
    </section>
  );
}

/** Reprise des données (VF-29, EF-59) : gabarits par type, dépôt d'un lot validé sans rien écrire, lots et rapports, application. */
function OngletReprise({ peutReprendre }: ProprietesReprise) {
  const types = useTypesReprise();
  const [consulte, setConsulte] = useState<string | null>(null);
  const consulter = (lot: LotReprise) => setConsulte(lot.id);
  const { t } = useTranslation();
  return (
    <>
      <p>{t("integration.reprise.explication")}</p>
      {types.isError && <AlerteErreur erreur={types.error} />}
      {types.isSuccess && (
        <>
          {peutReprendre && <CarteNouveauLot types={types.data} onConsulter={consulter} />}
          <Gabarits types={types.data} />
        </>
      )}
      <SectionLots peutReprendre={peutReprendre} onConsulter={consulter} />
      {consulte !== null && <RapportLot key={consulte} id={consulte} onFermer={() => setConsulte(null)} />}
    </>
  );
}

/** Onglets dans leur ordre ; `?onglet=financier` ou `?onglet=reprise` ouvre directement l'onglet (lien direct, essais de bout en bout). */
const ONGLETS: readonly string[] = ["connecteurs", "financier", "reprise"];

/**
 * Connecteurs et reprise des données (maquette 23) : onglet « Connecteurs » (VF-28 : connecteurs fournisseurs, journal, envois
 * de bons, avis de livraison), onglet « Connecteur financier » (VF-27) et onglet « Reprise des données » (VF-29).
 */
export function PageConnecteursReprise({ peutReprendre, peutConnecter }: Proprietes) {
  const { t } = useTranslation();
  const [parametres, setParametres] = useSearchParams();
  const actif = Math.max(0, ONGLETS.indexOf(parametres.get("onglet") ?? ""));
  const setActif = (rang: number) => setParametres({ onglet: ONGLETS[rang] ?? "connecteurs" }, { replace: true });
  return (
    <main>
      <h1>{t("integration.reprise.titre")}</h1>
      <Onglets libelle={t("integration.echanges.onglets")} actif={actif} onChanger={setActif} onglets={[
        { cle: "connecteurs", libelle: t("integration.echanges.ongletConnecteurs"), contenu: <PageConnecteursFournisseurs peutConnecter={peutConnecter} /> },
        { cle: "financier", libelle: t("integration.echanges.ongletFinancier"), contenu: <PageConnecteurFinancier peutConnecter={peutConnecter} /> },
        { cle: "reprise", libelle: t("integration.echanges.ongletReprise"), contenu: <OngletReprise peutReprendre={peutReprendre} /> },
      ]} />
    </main>
  );
}
