import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { CoutRecette, LigneCout, Reference } from "../../domaine/modele/Cout";
import { libelleReference } from "../../domaine/regle/references";
import { Montant } from "../composant/Montant";
import { useFormatMontant } from "../composant/useFormatMontant";

interface Proprietes {
  readonly cout: CoutRecette;
  readonly unites: readonly Reference[];
  readonly onFermer: () => void;
}

function Quantite({ ligne, unites }: { readonly ligne: LigneCout; readonly unites: readonly Reference[] }) {
  const { t, i18n } = useTranslation();
  if (ligne.quantite === null || ligne.uniteId === null) return <>{t("cout.detail.inconvertible")}</>;
  return <>{`${formaterNombre(ligne.quantite, i18n.language)} ${libelleReference(unites, ligne.uniteId, i18n.language)}`}</>;
}

function articleRetenu(ligne: LigneCout): string {
  if (ligne.offre === null) return "";
  return [ligne.offre.codeProduit, ligne.offre.format].filter((partie) => partie !== "").join(" — ");
}

function LigneDetail({ ligne, unites, devise }: { readonly ligne: LigneCout; readonly unites: readonly Reference[];
  readonly devise: string }) {
  const { t } = useTranslation();
  const formater = useFormatMontant(devise);
  const offre = ligne.offre;
  return (
    <tr>
      <th scope="row">{ligne.denree ?? t("cout.denreeInconnue")}</th>
      <td className="nombre" data-libelle={t("cout.detail.colonne.quantite")}><Quantite ligne={ligne} unites={unites} /></td>
      <td data-libelle={t("cout.detail.colonne.fournisseur")}>
        {offre === null ? t("cout.detail.aucuneOffre") : offre.fournisseur || t("cout.detail.fournisseurInconnu")}
      </td>
      <td data-libelle={t("cout.detail.colonne.article")}>{articleRetenu(ligne)}</td>
      <td className="nombre" data-libelle={t("cout.detail.colonne.prix")}>{offre === null ? "" : formater(offre.prix)}</td>
      <td className="nombre" data-libelle={t("cout.detail.colonne.coutUnitaire")}>{offre === null ? "" : formater(offre.coutUnitaire)}</td>
      <td className="nombre" data-libelle={t("cout.detail.colonne.cout")}>
        {ligne.cout === null ? t(`cout.detail.cause.${ligne.cause ?? "SANS_PRIX"}`) : formater(ligne.cout)}
      </td>
    </tr>
  );
}

/** Décomposition du coût par ingrédient : quantité en unité principale, offre retenue (fournisseur, article, prix) et coût. */
export function ModaleDetailCout({ cout, unites, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  return (
    <ModaleDialogue titre={t("cout.detail.titre", { nom: cout.nom })} onFermer={onFermer}>
      <p>{t("cout.detail.resume", { version: cout.version, portions: formaterNombre(cout.portions, i18n.language) })}</p>
      <p>
        {t("cout.detail.total")} <strong><Montant valeur={cout.cout} devise={cout.devise} estMinimum={cout.estPartiel} /></strong>
        {" · "}
        {t("cout.detail.parPortion")} <strong><Montant valeur={cout.coutParPortion} devise={cout.devise} estMinimum={cout.estPartiel} /></strong>
      </p>
      {cout.estPartiel && <p className="avertissement">{t("cout.detail.partiel")}</p>}
      {/* Sans zone défilante (une région défilante devrait recevoir le focus) : sous 36 rem, les lignes s'empilent en cartes. */}
      <table className="tableau-empile tableau-couts">
          <caption>{t("cout.detail.legende")}</caption>
          <thead>
            <tr>
              <th scope="col">{t("cout.detail.colonne.denree")}</th>
              <th scope="col" className="nombre">{t("cout.detail.colonne.quantite")}</th>
              <th scope="col">{t("cout.detail.colonne.fournisseur")}</th>
              <th scope="col">{t("cout.detail.colonne.article")}</th>
              <th scope="col" className="nombre">{t("cout.detail.colonne.prix")}</th>
              <th scope="col" className="nombre">{t("cout.detail.colonne.coutUnitaire")}</th>
              <th scope="col" className="nombre">{t("cout.detail.colonne.cout")}</th>
            </tr>
          </thead>
          <tbody>{cout.lignes.map((ligne) => <LigneDetail key={ligne.rang} ligne={ligne} unites={unites} devise={cout.devise} />)}</tbody>
      </table>
    </ModaleDialogue>
  );
}
