import React, { useEffect, useMemo, useState } from "react";
import { useNavigate, useParams, useLocation } from "react-router-dom";
import MainLayout from "@/components/layout/MainLayout";
import { ArrowLeft, Share2, Clock, Star } from "lucide-react";
import { Button } from "@/components/ui/button";
import { supabase } from "@/integrations/supabase/client";
import { formatConvertedPrice, getSelectedCurrency } from "@/lib/currency";
import { toast } from "sonner";

interface PromoState {
  id?: string;
  title?: string;
  image_url?: string;
  product_ids?: string[];
  product_id?: string | null;
  expires_at?: string | null;
}

const PromotionCollection = () => {
  const navigate = useNavigate();
  const { id } = useParams();
  const location = useLocation();
  const navState = (location.state as PromoState | null) || null;

  const [promo, setPromo] = useState<PromoState | null>(navState);
  const [products, setProducts] = useState<any[]>([]);
  const [loading, setLoading] = useState(true);
  const [filter, setFilter] = useState<"all" | "lowest" | "top" | "limited">("all");
  const [nowMs, setNowMs] = useState(Date.now());
  const [currency, setCurrency] = useState(getSelectedCurrency());

  useEffect(() => {
    const onCurr = (e: Event) => setCurrency((e as CustomEvent).detail || getSelectedCurrency());
    window.addEventListener("eyefield-currency-change", onCurr);
    return () => window.removeEventListener("eyefield-currency-change", onCurr);
  }, []);

  useEffect(() => {
    const iv = window.setInterval(() => setNowMs(Date.now()), 1000);
    return () => window.clearInterval(iv);
  }, []);

  useEffect(() => {
    (async () => {
      setLoading(true);
      let activePromo = navState;
      if (!activePromo && id) {
        const { data } = await supabase.from("promo_cards").select("*").eq("id", id).maybeSingle();
        if (data) activePromo = data;
      }
      setPromo(activePromo);

      const ids = Array.from(
        new Set([
          ...(activePromo?.product_ids || []),
          ...(activePromo?.product_id ? [activePromo.product_id] : []),
        ])
      );

      const { data: allProds } = await supabase.from("products").select("*").order("created_at", { ascending: false });
      const list = allProds || [];
      if (ids.length > 0) {
        setProducts(list.filter((p) => ids.includes(p.id)));
      } else {
        const ltd = list.filter((p) => p.is_limited_edition);
        setProducts(ltd.length > 0 ? ltd : list.slice(0, 12));
      }
      setLoading(false);
    })();
  }, [id]);

  const countdown = useMemo(() => {
    if (!promo?.expires_at) return null;
    const exp = new Date(promo.expires_at).getTime();
    if (!Number.isFinite(exp)) return null;
    const rem = Math.max(0, exp - nowMs);
    if (rem === 0) return "Offer Ended";
    const total = Math.floor(rem / 1000);
    const d = Math.floor(total / 86400);
    const h = Math.floor((total % 86400) / 3600);
    const m = Math.floor((total % 3600) / 60);
    const s = total % 60;
    if (d > 0) return `Ends in ${d}d ${h}h ${m}m`;
    if (h > 0) return `Ends in ${h}h ${m}m ${s}s`;
    return `Ends in ${m}m ${s}s`;
  }, [promo?.expires_at, nowMs]);

  const displayed = useMemo(() => {
    const copy = [...products];
    if (filter === "lowest") return copy.sort((a, b) => (a.current_price || 0) - (b.current_price || 0));
    if (filter === "top") return copy.sort((a, b) => (b.rating_avg || 0) - (a.rating_avg || 0));
    if (filter === "limited") return copy.filter((p) => p.is_limited_edition);
    return copy;
  }, [products, filter]);

  const handleShare = async () => {
    const url = window.location.href;
    try {
      if (navigator.share) {
        await navigator.share({ title: promo?.title || "Cascadea Spotlight", url });
      } else {
        await navigator.clipboard.writeText(url);
        toast.success("Promotion link copied!");
      }
    } catch {
      // cancelled
    }
  };

  return (
    <MainLayout>
      <div className="max-w-5xl mx-auto px-4 py-6 pb-24 space-y-6">
        <div className="flex items-center justify-between">
          <Button variant="ghost" onClick={() => navigate(-1)} className="rounded-full gap-2">
            <ArrowLeft size={18} /> Back
          </Button>
          <Button variant="outline" onClick={handleShare} className="rounded-full gap-2">
            <Share2 size={16} /> Share Campaign
          </Button>
        </div>

        {/* Hero Banner */}
        <div className="relative w-full h-56 md:h-72 rounded-[28px] overflow-hidden shadow-md bg-muted">
          {promo?.image_url && (
            <img src={promo.image_url} alt={promo.title || "Spotlight"} className="w-full h-full object-cover" />
          )}
          <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/30 to-transparent" />
          <div className="absolute bottom-5 left-5 right-5 text-white space-y-2">
            <div className="flex flex-wrap items-center gap-2">
              <span className="px-3 py-1 rounded-full bg-[#FF9800] text-[11px] font-black uppercase tracking-wider">
                Cascadea Spotlight
              </span>
              {countdown && (
                <span className="inline-flex items-center gap-1 px-3 py-1 rounded-full bg-red-500 text-[11px] font-bold">
                  <Clock size={12} /> {countdown}
                </span>
              )}
            </div>
            <h1 className="text-2xl md:text-4xl font-black tracking-tight">
              {promo?.title || "Featured Promotions"}
            </h1>
            <p className="text-xs md:text-sm text-white/80 font-medium">
              {products.length} curated deal{products.length === 1 ? "" : "s"}
            </p>
          </div>
        </div>

        {/* Quick Filter / Sort Pills */}
        <div className="flex items-center gap-2 overflow-x-auto no-scrollbar">
          {[
            { id: "all", label: "All Deals" },
            { id: "lowest", label: "Lowest Price" },
            { id: "top", label: "Top Rated" },
            { id: "limited", label: "Limited Edition" },
          ].map((tab) => (
            <button
              key={tab.id}
              onClick={() => setFilter(tab.id as typeof filter)}
              className={`px-4 py-2 rounded-full text-xs font-bold whitespace-nowrap transition-colors ${
                filter === tab.id
                  ? "bg-[#FF9800] text-white"
                  : "bg-card border border-border text-foreground hover:bg-secondary"
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        {/* Product Grid */}
        {loading ? (
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            {[1, 2, 3, 4].map((n) => (
              <div key={n} className="aspect-[3/4] rounded-[22px] bg-muted animate-pulse" />
            ))}
          </div>
        ) : displayed.length === 0 ? (
          <div className="text-center py-16 text-muted-foreground">No products in this promotion yet.</div>
        ) : (
          <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
            {displayed.map((prod) => (
              <div
                key={prod.id}
                onClick={() => navigate(`/marketplace/${prod.id}`)}
                className="group relative aspect-[3/4] rounded-[22px] overflow-hidden bg-card border border-border shadow-sm cursor-pointer"
              >
                <img
                  src={prod.media_urls?.[0] || "/placeholder.svg"}
                  alt={prod.name}
                  className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                />
                <span className="absolute top-2.5 right-2.5 px-2.5 py-1 rounded-full bg-[#FF9800] text-white text-[11px] font-black shadow">
                  {formatConvertedPrice(prod.current_price || 0, prod.currency, currency)}
                </span>
                {prod.is_limited_edition && (
                  <span className="absolute top-2.5 left-2.5 px-2 py-0.5 rounded-full bg-red-500 text-white text-[10px] font-bold">
                    Limited
                  </span>
                )}
                <div className="absolute inset-x-0 bottom-0 p-3 bg-gradient-to-t from-black/85 via-black/55 to-transparent text-white">
                  <p className="font-bold text-sm line-clamp-2 leading-snug">{prod.name}</p>
                  <div className="flex items-center gap-1 mt-1 text-amber-400 text-xs font-semibold">
                    <Star size={12} className="fill-amber-400" />
                    <span>{Number(prod.rating_avg || 0).toFixed(1)}</span>
                  </div>
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </MainLayout>
  );
};

export default PromotionCollection;
