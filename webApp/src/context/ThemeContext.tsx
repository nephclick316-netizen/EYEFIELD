import React, { createContext, useContext, useEffect, useState } from "react";

type Theme = "dark" | "light";
export type AccentPaletteId = "forest" | "navy" | "ocean" | "purple" | "sunset" | "crimson";

export const ACCENT_PALETTES: { id: AccentPaletteId; label: string; hex: string }[] = [
  { id: "forest", label: "Forest Green", hex: "#17331E" },
  { id: "navy", label: "Deep Navy", hex: "#1D3557" },
  { id: "ocean", label: "Ocean Blue", hex: "#0284C7" },
  { id: "purple", label: "Royal Purple", hex: "#7C3AED" },
  { id: "sunset", label: "Sunset Amber", hex: "#EA580C" },
  { id: "crimson", label: "Crimson Rose", hex: "#BE123C" },
];

interface ThemeContextType {
  theme: Theme;
  setTheme: (theme: Theme) => void;
  toggleTheme: () => void;
  accentPalette: AccentPaletteId;
  setAccentPalette: (palette: AccentPaletteId) => void;
}

const ThemeContext = createContext<ThemeContextType | undefined>(undefined);

export const ThemeProvider: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [theme, setTheme] = useState<Theme>(() => {
    const saved = localStorage.getItem("eyefield-theme");
    if (saved === "dark" || saved === "light") return saved;
    return window.matchMedia("(prefers-color-scheme: dark)").matches ? "dark" : "light";
  });

  const [accentPalette, setAccentPalette] = useState<AccentPaletteId>(() => {
    const saved = localStorage.getItem("eyefield-accent") as AccentPaletteId | null;
    if (saved && ACCENT_PALETTES.some((p) => p.id === saved)) return saved;
    return "forest";
  });

  useEffect(() => {
    const root = window.document.documentElement;
    root.classList.remove("light", "dark");
    root.classList.add(theme);
    localStorage.setItem("eyefield-theme", theme);
  }, [theme]);

  useEffect(() => {
    const root = window.document.documentElement;
    root.setAttribute("data-accent", accentPalette);
    localStorage.setItem("eyefield-accent", accentPalette);
  }, [accentPalette]);

  const toggleTheme = () => setTheme((prev) => (prev === "dark" ? "light" : "dark"));

  return (
    <ThemeContext.Provider value={{ theme, setTheme, toggleTheme, accentPalette, setAccentPalette }}>
      {children}
    </ThemeContext.Provider>
  );
};

export const useTheme = () => {
  const context = useContext(ThemeContext);
  if (!context) throw new Error("useTheme must be used within a ThemeProvider");
  return context;
};
