import React from "react";

export interface BadgeSpec {
  id: string;
  label: string;
  symbol: string;
  color: string;
  bg: string;
  privilegeSummary: string;
}

export const EYEFIELD_BADGES: BadgeSpec[] = [
  {
    id: "verified",
    label: "Verified",
    symbol: "✓",
    color: "#2563EB",
    bg: "rgba(37, 99, 235, 0.14)",
    privilegeSummary: "Identity verified trust checkmark across EyeField",
  },
  {
    id: "seller",
    label: "Trusted Seller",
    symbol: "★",
    color: "#FF9800",
    bg: "rgba(255, 152, 0, 0.14)",
    privilegeSummary: "Trusted Cascadea merchant & Spotlight promo priority",
  },
  {
    id: "creator",
    label: "Top Creator",
    symbol: "✦",
    color: "#8B5CF6",
    bg: "rgba(139, 92, 246, 0.14)",
    privilegeSummary: "Highlighted Echoes & Pulse creator discovery",
  },
  {
    id: "vip",
    label: "EyeField VIP",
    symbol: "♛",
    color: "#D97706",
    bg: "rgba(217, 119, 6, 0.16)",
    privilegeSummary: "Pro Endocard AI model & EyeField One early access",
  },
];

export function getBadgeSpec(badge?: string | null): BadgeSpec | undefined {
  if (!badge) return undefined;
  return EYEFIELD_BADGES.find((b) => b.id === badge.trim().toLowerCase());
}

export const UserBadgeChip: React.FC<{ badge?: string | null; showLabel?: boolean; className?: string }> = ({
  badge,
  showLabel = false,
  className = "",
}) => {
  const spec = getBadgeSpec(badge);
  if (!spec) return null;
  return (
    <span
      title={`${spec.label} — ${spec.privilegeSummary}`}
      style={{ backgroundColor: spec.bg, color: spec.color }}
      className={`inline-flex items-center gap-1 rounded-full px-2 py-0.5 text-[11px] font-bold leading-none ${className}`}
    >
      <span>{spec.symbol}</span>
      {showLabel && <span>{spec.label}</span>}
    </span>
  );
};
