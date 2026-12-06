import { useTranslation } from "react-i18next";
import type { SyntheseSite } from "../../domaine/modele/Inventaire";
import { formaterInstant, formaterJour } from "../../domaine/regle/quantites";
import { useFormatMontant } from "./useFormatMontant";

function Carte({ libelle, valeur, precision }: { readonly libelle: string; readonly valeur: string; readonly precision: string }) {
  return (
    <li className="indicateur">
      <span className="indicateur-libelle">{libelle}</span>
      <strong className="indicateur-valeur">{valeur}</strong>
      <span className="indicateur-precision">{precision}</span>
    </li>
  );
}

/** Indicateurs de la maquette 14 : valeur (EF-31), écart de la dernière prise, denrées à surveiller, prise en cours. */
export function IndicateursSite({ synthese }: { readonly synthese: SyntheseSite }) {
  const { t, i18n } = useTranslation();
  const montant = useFormatMontant();
  const derniere = synthese.dernierePrise;
  const enCours = synthese.priseEnCours;
  const aSurveiller = synthese.nombreNegatifs + synthese.nombreHorsSeuil;
  return (
    <ul className="indicateurs" aria-label={t("inventaire.indicateurs.libelle")}>
      <Carte libelle={t("inventaire.indicateurs.valeur")} valeur={montant(synthese.valeur)}
        precision={t("inventaire.indicateurs.denrees", { count: synthese.nombreDenrees })} />
      <Carte libelle={t("inventaire.indicateurs.ecart")} valeur={derniere === null ? "—" : montant(derniere.ecartValeur, true)}
        precision={derniere === null ? t("inventaire.indicateurs.aucunePrise")
          : t("inventaire.indicateurs.priseDu", { date: formaterJour(derniere.termineeLe, i18n.language) })} />
      <Carte libelle={t("inventaire.indicateurs.aSurveiller")} valeur={String(aSurveiller)}
        precision={t("inventaire.indicateurs.detailSurveiller", { negatifs: synthese.nombreNegatifs, horsSeuil: synthese.nombreHorsSeuil,
          seuil: synthese.seuilEcart })} />
      <Carte libelle={t("inventaire.indicateurs.priseEnCours")} valeur={enCours === null ? t("inventaire.indicateurs.aucune") : t("inventaire.indicateurs.oui")}
        precision={enCours === null ? t("inventaire.indicateurs.aucunePriseEnCours")
          : t("inventaire.indicateurs.commencee", { instant: formaterInstant(enCours.commenceeLe, i18n.language),
            auteur: enCours.commenceePar ?? t("inventaire.auteurInconnu") })} />
    </ul>
  );
}
