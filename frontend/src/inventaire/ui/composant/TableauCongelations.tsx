import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import type { Congelation, Reference } from "../../domaine/modele/Inventaire";
import { formaterQuantite } from "../../domaine/regle/quantites";
import { EtiquetteEcheance } from "./EtiquetteEcheance";
import { useQuantiteAvecUnite } from "./useLibelles";

interface Proprietes {
  readonly congelations: readonly Congelation[];
  readonly unites: readonly Reference[];
  readonly peutEnregistrer: boolean;
  readonly onRetirer: (congelation: Congelation, commande: HTMLElement) => void;
}

/** Produit : nom, puis « surplus » ou le lot du fournisseur. */
function Produit({ congelation }: { readonly congelation: Congelation }) {
  const { t } = useTranslation();
  const produit = congelation.produit;
  const precision = produit.type === "SURPLUS" ? t("inventaire.congelation.deSurplus")
    : t("inventaire.congelation.deLot", { numero: produit.numeroLot ?? t("inventaire.lots.sansNumero") });
  return <>{produit.nom} <span className="precision">({precision})</span></>;
}

function Ligne({ congelation, unites, peutEnregistrer, onRetirer }: Omit<Proprietes, "congelations"> & { readonly congelation: Congelation }) {
  const { t, i18n } = useTranslation();
  const quantite = useQuantiteAvecUnite(unites);
  const restante = congelation.uniteId === null
    ? t("inventaire.congelation.enPortions", { portions: formaterQuantite(congelation.restante, i18n.language) })
    : quantite(congelation.restante, congelation.uniteId);
  const emplacement = [congelation.emplacement.nomLieu, congelation.emplacement.precision].filter((partie) => partie !== null).join(", ");
  const retirable = peutEnregistrer && congelation.produit.type === "SURPLUS" && congelation.restante > 0;
  return (
    <tr>
      <th scope="row"><Produit congelation={congelation} /></th>
      <td className="nombre" data-libelle={t("inventaire.congelation.restante")}>{restante}</td>
      <td data-libelle={t("inventaire.congelation.emplacement")}>{emplacement}</td>
      <td data-libelle={t("inventaire.congelation.congeleLe")}>{formaterDateCivile(congelation.congeleLe, i18n.language)}</td>
      <td data-libelle={t("inventaire.congelation.utiliserAvant")}>
        {formaterDateCivile(congelation.utiliserAuPlusTard, i18n.language)} <EtiquetteEcheance echeance={congelation.echeance} cle="congelation" />
      </td>
      <td data-libelle={t("inventaire.congelation.auteur")}>{congelation.auteur ?? t("inventaire.auteurInconnu")}</td>
      <td data-libelle={t("inventaire.congelation.actions")}>
        {retirable ? <button type="button" onClick={(evenement) => onRetirer(congelation, evenement.currentTarget)}>
          {t("inventaire.congelation.retirer", { produit: congelation.produit.nom })}</button>
          : congelation.produit.type === "DENREE" && t("inventaire.congelation.parMouvements")}
      </td>
    </tr>
  );
}

/** « Au congélateur » : produit, ce qui reste, emplacement, utiliser avant (« Utiliser en priorité » à l'approche de l'échéance). */
export function TableauCongelations({ congelations, unites, peutEnregistrer, onRetirer }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile">
      <caption>{t("inventaire.congelation.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("inventaire.congelation.produit")}</th>
          <th scope="col" className="nombre">{t("inventaire.congelation.restante")}</th>
          <th scope="col">{t("inventaire.congelation.emplacement")}</th>
          <th scope="col">{t("inventaire.congelation.congeleLe")}</th>
          <th scope="col">{t("inventaire.congelation.utiliserAvant")}</th>
          <th scope="col">{t("inventaire.congelation.auteur")}</th>
          <th scope="col">{t("inventaire.congelation.actions")}</th>
        </tr>
      </thead>
      <tbody>
        {congelations.map((congelation) => <Ligne key={congelation.id} congelation={congelation} unites={unites}
          peutEnregistrer={peutEnregistrer} onRetirer={onRetirer} />)}
      </tbody>
    </table>
  );
}
