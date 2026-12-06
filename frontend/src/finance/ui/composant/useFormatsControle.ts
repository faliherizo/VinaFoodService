import { useTranslation } from "react-i18next";
import { signe } from "../../domaine/regle/controlePrix";

/** Montant dans la devise de la facture, écrit selon la langue. */
export function useFormatDevise(): (montant: number, devise: string) => string {
  const { i18n } = useTranslation();
  return (montant: number, devise: string) => new Intl.NumberFormat(i18n.language, { style: "currency", currency: devise }).format(montant);
}

/** Quantité écrite selon la langue, au plus 3 décimales. */
export function useFormatNombre(): (valeur: number) => string {
  const { i18n } = useTranslation();
  const format = new Intl.NumberFormat(i18n.language, { maximumFractionDigits: 3 });
  return (valeur: number) => format.format(valeur);
}

/** Écart signé : la forme vue (« +48,00 $ ») et la forme lue (« plus 48,00 $ »), jamais par la seule couleur. */
export function useEcritureEcart(): (montant: number, devise: string) => { readonly vu: string; readonly lu: string } {
  const { t } = useTranslation();
  const devise = useFormatDevise();
  return (montant: number, code: string) => {
    const valeur = devise(Math.abs(montant), code);
    const sens = signe(montant);
    return { vu: t(`controlePrix.ecart.vu.${sens}`, { montant: valeur }), lu: t(`controlePrix.ecart.lu.${sens}`, { montant: valeur }) };
  };
}

/** Date civile ISO (`AAAA-MM-JJ`) écrite en toutes lettres selon la langue. */
export function useFormatJour(): (jour: string) => string {
  const { i18n } = useTranslation();
  const format = new Intl.DateTimeFormat(i18n.language, { day: "numeric", month: "long", year: "numeric", timeZone: "UTC" });
  return (jour: string) => format.format(new Date(`${jour}T00:00:00Z`));
}
