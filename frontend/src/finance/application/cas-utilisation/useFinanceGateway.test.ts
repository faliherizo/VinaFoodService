import { renderHook } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { useFinanceGateway } from "./useFinanceGateway";

describe("useFinanceGateway", () => {
  it("exige que l'application fournisse le port finance", () => {
    // Act
    const lecture = () => renderHook(() => useFinanceGateway());

    // Assert
    expect(lecture).toThrow("ContexteFinance absent");
  });
});
