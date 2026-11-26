"use client";

import React, { useEffect, useState } from "react";
import { useNavigate } from "react-router-dom";
import { Carousel, CarouselContent, CarouselItem, type CarouselApi } from "@/components/ui/carousel";
import Autoplay from "embla-carousel-autoplay";
import { supabase } from "@/integrations/supabase/client";

interface MarketplacePromosProps {
  promos?: any[];
}

/**
 * Full-width Cascadea Promotional Banner Carousel:
 * - Auto-slides every 3 seconds in a continuous loop when multiple active banners exist
 * - Automatically filters out & self-deletes expired banners
 * - Tapping any banner opens the dedicated Cascadea Spotlight Promotion Collection page
 */
const MarketplacePromos: React.FC<MarketplacePromosProps> = ({ promos: propPromos }) => {
  const navigate = useNavigate();
  const [livePromos, setLivePromos] = useState<any[]>(propPromos || []);
  const [api, setApi] = useState<CarouselApi>();
  const [current, setCurrent] = useState(0);

  useEffect(() => {
    (async () => {
      try {
        const { data } = await supabase
          .from("promo_cards")
          .select("*")
          .order("created_at", { ascending: false });
        if (data && data.length > 0) {
          const now = Date.now();
          const active: any[] = [];
          for (const card of data) {
            const exp = card.expires_at ? new Date(card.expires_at).getTime() : 0;
            if (exp > 0 && now > exp) {
              supabase.from("promo_cards").delete().eq("id", card.id).then(() => {});
            } else {
              active.push(card);
            }
          }
          setLivePromos(active);
        } else if (propPromos && propPromos.length > 0) {
          setLivePromos(propPromos);
        }
      } catch {
        if (propPromos) setLivePromos(propPromos);
      }
    })();
  }, [propPromos]);

  useEffect(() => {
    if (!api) return;
    setCurrent(api.selectedScrollSnap());
    api.on("select", () => setCurrent(api.selectedScrollSnap()));
  }, [api]);

  if (livePromos.length === 0) return null;

  return (
    <div className="w-full space-y-2.5">
      <Carousel
        setApi={setApi}
        opts={{ loop: livePromos.length > 1 }}
        plugins={livePromos.length > 1 ? [Autoplay({ delay: 3000, stopOnInteraction: false })] : []}
        className="w-full"
      >
        <CarouselContent>
          {livePromos.map((promo, idx) => {
            const imageUrl = promo.image_url || promo.image;
            const title = promo.title || "Cascadea Spotlight";
            const productCount = Array.isArray(promo.product_ids) ? promo.product_ids.length : promo.product_id ? 1 : 0;
            return (
              <CarouselItem key={promo.id || idx}>
                <div
                  onClick={() => {
                    const ext = (promo.external_url || "").trim();
                    if (ext.startsWith("profile:")) {
                      navigate(`/profile/${ext.replace("profile:", "")}`);
                    } else if (promo.id) {
                      navigate(`/promotions/${promo.id}`, { state: promo });
                    } else {
                      navigate("/shop");
                    }
                  }}
                  className="w-full h-48 sm:h-60 md:h-72 rounded-[24px] relative overflow-hidden shadow-md cursor-pointer group bg-muted"
                >
                  <img
                    src={imageUrl}
                    alt={title}
                    className="absolute inset-0 w-full h-full object-cover transition-transform duration-700 group-hover:scale-105"
                  />
                  <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/25 to-transparent" />
                  <span className="absolute top-3.5 left-3.5 px-3 py-1 rounded-full bg-[#FF9800] text-white text-[10px] font-black uppercase tracking-wider shadow">
                    {productCount > 1 ? `${productCount} DEALS` : "SPOTLIGHT"}
                  </span>
                  <div className="absolute bottom-4 left-4 right-4 text-white">
                    <h3 className="text-lg sm:text-2xl font-black tracking-tight line-clamp-1">{title}</h3>
                    <p className="text-xs text-white/85 font-medium">Tap to view all promotions under this banner</p>
                  </div>
                </div>
              </CarouselItem>
            );
          })}
        </CarouselContent>
      </Carousel>

      {livePromos.length > 1 && (
        <div className="flex items-center justify-center gap-1.5">
          {livePromos.map((_, idx) => (
            <button
              key={idx}
              type="button"
              onClick={() => api?.scrollTo(idx)}
              className={`h-1.5 rounded-full transition-all ${
                current === idx ? "w-5 bg-[#FF9800]" : "w-1.5 bg-border"
              }`}
              aria-label={`Slide ${idx + 1}`}
            />
          ))}
        </div>
      )}
    </div>
  );
};

export default MarketplacePromos;
