import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useCoutVersion } from "../../application/cas-utilisation/useCoutRecette";
import type { CoutRecette, DemandeCoutVersion, LigneCoutRecette } from "../../domaine/modele/Cout";
import { formaterMontant } from "../../domaine/regle/couts";
import { CoutPartiel } from "./CellulesCout";
import { ChoixSiteCout } from "./ChoixSiteCout";
import { MontantCout } from "./MontantCout";
import { useSiteCout } from "./useSiteCout";

interface Proprietes {
  readonly recetteId: string;
  readonly numero: number;
  /** Portions à produire (absentes : celles de base) et composantes choisies : la carte suit la variante et la mise à l'échelle. */
  readonly demande: Omit<DemandeCoutVersion, "siteId">;
  readonly estGabarit: boolean;
}

/** « Poulet — Distribution Nord : 5,40 $ », ou la cause d'une ligne sans coût (ADR 0104). */
function LigneCout({ ligne, devise }: { readonly ligne: LigneCoutRecette; readonly devise: string }) {
  const { t, i18n } = useTranslation();
  const denree = ligne.denree ?? t("recette.cout.ingredientInconnu", { rang: ligne.rang });
  if (ligne.cout === null) return <li>{t(`recette.cout.cause.${ligne.cause ?? "SANS_PRIX"}`, { denree })}</li>;
  return <li>{t("recette.cout.ligne", { denree, fournisseur: ligne.fournisseur ?? t("recette.cout.fournisseurInconnu"),
    montant: formaterMontant(ligne.cout, devise, i18n.language) })}</li>;
}

/** Intervalle écrit ; un gabarit est « Variable », suivi de l'intervalle de la variante lue. */
function Intervalle({ cout, estGabarit }: { readonly cout: CoutRecette; readonly estGabarit: boolean }) {
  const { t } = useTranslation();
  const intervalle = cout.estPartiel ? t("recette.cout.nonDisponible") : t(`recette.cout.intervalle.${cout.intervalle ?? "AUCUN"}`);
  return <>{estGabarit ? t("recette.cout.variableAvec", { intervalle }) : intervalle}</>;
}

function DetailCout({ cout, estGabarit }: { readonly cout: CoutRecette; readonly estGabarit: boolean }) {
  const { t, i18n } = useTranslation();
  return (
    <>
      <dl className="resume-cout">
        <dt>{t("recette.cout.recette", { portions: formaterNombre(cout.portions, i18n.language) })}</dt>
        <dd><MontantCout valeur={cout.cout} devise={cout.devise} estMinimum={cout.estPartiel} /></dd>
        <dt>{t("recette.cout.parPortion")}</dt>
        <dd>{cout.estPartiel ? <CoutPartiel cout={cout} /> : <MontantCout valeur={cout.coutParPortion} devise={cout.devise} estMinimum={false} />}</dd>
        <dt>{t("recette.cout.intervalleTitre")}</dt>
        <dd><Intervalle cout={cout} estGabarit={estGabarit} /></dd>
      </dl>
      <h3>{t("recette.cout.lignes")}</h3>
      <ul className="liste-recette">{cout.lignes.map((ligne) => <LigneCout key={ligne.rang} ligne={ligne} devise={cout.devise} />)}</ul>
      <p className="detail-ligne">{t("recette.cout.prixDuJour")}</p>
    </>
  );
}

function CoutAuSite({ recetteId, numero, demande, estGabarit, siteId }: Proprietes & { readonly siteId: string }) {
  const { t } = useTranslation();
  const cout = useCoutVersion(recetteId, numero, { ...demande, siteId });
  if (siteId === "") return <p>{t("recette.cout.choisirSite")}</p>;
  if (cout.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (cout.isError) return <AlerteErreur erreur={cout.error} />;
  return <DetailCout cout={cout.data.cout} estGabarit={estGabarit} />;
}

/**
 * Coût de revient de la version (VF-88, EF-02, EF-08) au site choisi, aux prix du jour, dans la devise de tenue : il suit la variante
 * choisie ; un prix manquant rend le coût « Non disponible » et nomme l'ingrédient (jamais compté à 0).
 */
export function CarteCout(proprietes: Proprietes) {
  const { t } = useTranslation();
  const [siteId, choisirSite] = useSiteCout();
  return (
    <section aria-labelledby="titre-cout" className="carte-cout">
      <h2 id="titre-cout">{t("recette.cout.titre")}</h2>
      <ChoixSiteCout siteId={siteId} onChoisir={choisirSite} />
      <CoutAuSite {...proprietes} siteId={siteId} />
    </section>
  );
}

/** Coût du lot à la mise à l'échelle (EF-05) : un seul arrondi au cent ; partiel, c'est un minimum. Rien sans site. */
export function CoutLot({ recetteId, numero, demande }: Omit<Proprietes, "estGabarit">) {
  const { t, i18n } = useTranslation();
  const [siteId] = useSiteCout();
  const cout = useCoutVersion(recetteId, numero, { ...demande, siteId });
  if (siteId === "" || !cout.isSuccess) return null;
  return (
    <p className="cout-lot">
      {t("recette.cout.lot", { portions: formaterNombre(cout.data.lotPortions, i18n.language) })}{" "}
      <strong><MontantCout valeur={cout.data.lotCout} devise={cout.data.cout.devise} estMinimum={cout.data.cout.estPartiel} /></strong>
    </p>
  );
}
