export interface CurrencyOption {
  code: string;
  flag: string;
  name: string;
}

export const CURRENCY_OPTIONS: CurrencyOption[] = [
  { code: "USD", flag: "🇺🇸", name: "US Dollar" },
  { code: "UGX", flag: "🇺🇬", name: "Uganda Shilling" },
  { code: "BIF", flag: "🇧🇮", name: "Burundian Franc" },
  { code: "CDF", flag: "🇨🇩", name: "Congolese Franc" },
  { code: "KES", flag: "🇰🇪", name: "Kenyan Shilling" },
  { code: "TZS", flag: "🇹🇿", name: "Tanzanian Shilling" },
  { code: "RWF", flag: "🇷🇼", name: "Rwandan Franc" },
  { code: "ZAR", flag: "🇿🇦", name: "South African Rand" },
  { code: "NGN", flag: "🇳🇬", name: "Nigerian Naira" },
  { code: "GHS", flag: "🇬🇭", name: "Ghanaian Cedi" },
  { code: "XOF", flag: "🇸🇳", name: "West African CFA" },
  { code: "XAF", flag: "🇨🇲", name: "Central African CFA" },
  { code: "EUR", flag: "🇪🇺", name: "Euro" },
  { code: "GBP", flag: "🇬🇧", name: "British Pound" },
  { code: "SEK", flag: "🇸🇪", name: "Swedish Krona" },
  { code: "CAD", flag: "🇨🇦", name: "Canadian Dollar" },
  { code: "AED", flag: "🇦🇪", name: "UAE Dirham" },
  { code: "INR", flag: "🇮🇳", name: "Indian Rupee" },
  { code: "CNY", flag: "🇨🇳", name: "Chinese Yuan" },
  { code: "JPY", flag: "🇯🇵", name: "Japanese Yen" },
];

const FALLBACK_UGX_RATES: Record<string, number> = {
  UGX: 1.0,
  BIF: 0.78,
  XOF: 0.165,
  XAF: 0.165,
  ZAR: 0.0049,
  KES: 0.035,
  TZS: 0.69,
  RWF: 0.36,
  CDF: 0.76,
  NGN: 0.42,
  GHS: 0.0041,
  EUR: 0.00025,
  GBP: 0.00021,
  SEK: 0.00285,
  USD: 0.00027,
  CAD: 0.00037,
  JPY: 0.041,
  CNY: 0.00195,
  INR: 0.0228,
  AED: 0.00099,
};

const ZERO_DECIMAL_CURRENCIES = new Set(["UGX", "BIF", "RWF", "TZS", "CDF", "XOF", "XAF", "JPY", "HUF"]);

export function normalizeCurrencyCode(raw?: string | null): string {
  const c = (raw || "USD").trim().toUpperCase();
  if (c === "$" || c === "US$" || c === "DOLLAR" || c === "DOLLARS") return "USD";
  if (c === "€" || c === "EURO") return "EUR";
  if (c === "£" || c === "POUND") return "GBP";
  if (c === "FCFA" || c === "CFA") return "XOF";
  if (c === "USH" || c === "UGSH") return "UGX";
  if (c === "KSH") return "KES";
  if (c === "TSH") return "TZS";
  if (c === "FBU") return "BIF";
  if (c === "FRW") return "RWF";
  if (c === "FC") return "CDF";
  return c.slice(0, 3) || "USD";
}

export function getSelectedCurrency(): string {
  return localStorage.getItem("eyefield-currency") || "USD";
}

export function setSelectedCurrency(code: string) {
  const norm = normalizeCurrencyCode(code);
  localStorage.setItem("eyefield-currency", norm);
  window.dispatchEvent(new CustomEvent("eyefield-currency-change", { detail: norm }));
}

export function convertPrice(
  amount: number,
  fromCurrency?: string | null,
  toCurrency?: string | null,
  liveRates: Record<string, number> = FALLBACK_UGX_RATES
): number {
  const from = normalizeCurrencyCode(fromCurrency);
  const to = normalizeCurrencyCode(toCurrency);
  if (from === to) return amount;
  const fromRate = liveRates[from] ?? FALLBACK_UGX_RATES[from] ?? 1.0;
  const toRate = liveRates[to] ?? FALLBACK_UGX_RATES[to] ?? 1.0;
  if (fromRate <= 0) return amount;
  return (amount / fromRate) * toRate;
}

export function formatConvertedPrice(
  amount: number,
  fromCurrency?: string | null,
  toCurrency?: string | null,
  liveRates?: Record<string, number>
): string {
  const target = normalizeCurrencyCode(toCurrency || getSelectedCurrency());
  const converted = convertPrice(amount, fromCurrency, target, liveRates);
  const safe = Number.isFinite(converted) ? converted : 0;
  if (ZERO_DECIMAL_CURRENCIES.has(target)) {
    return `${target} ${Math.round(safe).toLocaleString()}`;
  }
  return `${target} ${safe.toLocaleString(undefined, { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
}
