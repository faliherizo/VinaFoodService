import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { Pagination } from "../../../commun/ui/composant/Pagination";
import {
  useCoutsRecettes, useFournisseursSite, useRecalculer, useReferencesCout, useSitesCout,
} from "../../application/cas-utilisation/useCouts";
import type { CoutRecette, FiltresCout, ReferencesCout } from "../../domaine/modele/Cout";
import { nombrePartiels } from "../../domaine/regle/montants";
import { CarteIntervalles } from "../composant/CarteIntervalles";
import { FiltresCouts } from "../composant/FiltresCouts";
import { TableauCouts } from "../composant/TableauCouts";
import { ModaleBornes } from "../modale/ModaleBornes";
import { ModaleDetailCout } from "../modale/ModaleDetailCout";

type Modale = { readonly nature: "detail"; readonly cout: CoutRecette } | { readonly nature: "bornes" };

interface Proprietes {
  /** `cout.ecrire` : bornes des intervalles modifiables (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
}

const AUCUNE_REFERENCE: ReferencesCout = { typesPlat: [], unites: [] };

/** Coûts d'une page : chargement, erreur, liste vide, bandeau des coûts partiels, tableau et pagination. */
function ListeCouts({ filtres, onDetail }: { readonly filtres: FiltresCout; readonly onDetail: (cout: CoutRecette) => void }) {
  const { t } = useTranslation();
  const [page, setPage] = useState(1);
  const couts = useCoutsRecettes(filtres, page);
  if (couts.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (couts.isError) return <AlerteErreur erreur={couts.error} />;
  if (couts.data.elements.length === 0) return <p>{t(filtres.typePlatId === "" ? "cout.aucuneRecette" : "cout.aucuneRecetteDuType")}</p>;
  const partiels = nombrePartiels(couts.data.elements);
  return (
    <>
      {partiels > 0 && <p className="avertissement"><strong>{t("cout.bandeau", { count: partiels })}</strong></p>}
      <TableauCouts couts={couts.data.elements} onDetail={onDetail} />
      <Pagination page={couts.data.page} totalPages={couts.data.totalPages} onChanger={setPage} />
    </>
  );
}

/** Le coût n'a de sens qu'au site choisi : le fournisseur qui le dessert fixe le prix des ingrédients (EF-10). */
function CoutsDuSite({ filtres, onDetail }: { readonly filtres: FiltresCout; readonly onDetail: (cout: CoutRecette) => void }) {
  const { t } = useTranslation();
  const fournisseurs = useFournisseursSite(filtres.siteId, filtres.date);
  if (filtres.siteId === "") return <p>{t("cout.choisirSite")}</p>;
  if (fournisseurs.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (fournisseurs.isError) return <AlerteErreur erreur={fournisseurs.error} />;
  if (fournisseurs.data.length === 0) return <p className="avertissement">{t("cout.aucunContrat")}</p>;
  return (
    <>
      <p>{t("cout.fournisseurs", { noms: fournisseurs.data.map((fournisseur) => fournisseur.nom || t("cout.detail.fournisseurInconnu")).join(", ") })}</p>
      <ListeCouts key={`${filtres.siteId}|${filtres.date}|${filtres.typePlatId}`} filtres={filtres} onDetail={onDetail} />
    </>
  );
}

/** Coût de revient des recettes au site et à la date des prix, classé par intervalle (VF-06, EF-08, EF-10, EF-12 ; maquette 07). */
export function PageCoutsRecettes({ peutEcrire }: Proprietes) {
  const { t } = useTranslation();
  const [filtres, setFiltres] = useState<FiltresCout>({ siteId: "", date: "", typePlatId: "" });
  const [modale, setModale] = useState<Modale | null>(null);
  const lectureSites = useSitesCout();
  const sites = lectureSites.data ?? [];
  const references = useReferencesCout().data ?? AUCUNE_REFERENCE;
  const recalculer = useRecalculer();
  const onDetail = (cout: CoutRecette) => setModale({ nature: "detail", cout });
  return (
    <main>
      <h1>{t("cout.titre")}</h1>
      <p>{t("cout.explication")}</p>
      {lectureSites.isError && <AlerteErreur erreur={lectureSites.error} />}
      <FiltresCouts filtres={filtres} sites={sites} typesPlat={references.typesPlat} onChanger={setFiltres}
        onRecalculer={() => { void recalculer(); }} />
      <CoutsDuSite filtres={filtres} onDetail={onDetail} />
      <CarteIntervalles typesPlat={references.typesPlat} peutEcrire={peutEcrire} onModifier={() => setModale({ nature: "bornes" })} />
      {modale?.nature === "detail" && <ModaleDetailCout cout={modale.cout} unites={references.unites} onFermer={() => setModale(null)} />}
      {modale?.nature === "bornes" && <ModaleBornes typesPlat={references.typesPlat} onFermer={() => setModale(null)} />}
    </main>
  );
}
