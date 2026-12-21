import { screen } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { DETAIL_EN_TRANSIT, REFERENCES_FINANCE } from "../../../test/donneesFinance";
import { rendreAvecTraductions } from "../../../test/rendu";
import type { DetailTransfert } from "../../domaine/modele/Finance";
import { ResumeTransfert } from "./LignesDetail";

describe("ResumeTransfert", () => {
  it("détaille les lots d'une ligne, congélation comprise, et le motif d'une annulation (VF-58)", () => {
    // Arrange
    const annule: DetailTransfert = { ...DETAIL_EN_TRANSIT, transfert: { ...DETAIL_EN_TRANSIT.transfert, etat: "ANNULE" },
      lignes: DETAIL_EN_TRANSIT.lignes.map((ligne) => (ligne.rang === 2
        ? { ...ligne, lots: [{ lotId: "l2", numero: null, peremption: null, congeleLe: "2026-12-01", quantite: 2 }] } : ligne)),
      actes: { ...DETAIL_EN_TRANSIT.actes, annulation: { par: "chef-camp", le: "2026-12-05T08:00:00Z" }, motifAnnulation: "Camion en panne" } };

    // Act
    rendreAvecTraductions(<ResumeTransfert detail={annule} references={REFERENCES_FINANCE} />);

    // Assert
    expect(screen.getByText("Motif de l'annulation")).toBeInTheDocument();
    expect(screen.getByText("Camion en panne")).toBeInTheDocument();
    const lots = screen.getAllByRole("list", { name: "Lots" });
    expect(lots).toHaveLength(2);
    expect(lots[0]).toHaveTextContent("Lot F-1042 : 5 kg, péremption 2027-01-15");
    expect(lots[1]).toHaveTextContent("Lot sans numéro : 2 kg, péremption non précisée, congelé le 2026-12-01");
  });

  it("n'affiche ni lots ni motif pour un transfert sans lot jamais annulé", () => {
    // Arrange
    const sansLot: DetailTransfert = { ...DETAIL_EN_TRANSIT, lignes: DETAIL_EN_TRANSIT.lignes.map((ligne) => ({ ...ligne, lots: [] })) };

    // Act
    rendreAvecTraductions(<ResumeTransfert detail={sansLot} references={REFERENCES_FINANCE} />);

    // Assert
    expect(screen.queryByRole("list", { name: "Lots" })).not.toBeInTheDocument();
    expect(screen.queryByText("Motif de l'annulation")).not.toBeInTheDocument();
  });
});
