import { renderHook } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { useControlePrixGateway } from "./useControlePrixGateway";

describe("useControlePrixGateway", () => {
  it("exige que l'application fournisse le port du contrôle des prix", () => {
    // Act
    const lecture = () => renderHook(() => useControlePrixGateway());

    // Assert
    expect(lecture).toThrow("ContexteControlePrix absent");
  });
});
