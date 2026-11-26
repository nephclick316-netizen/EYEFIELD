"use client";

import React, { useEffect, useRef, useState } from "react";
import { useNavigate } from "react-router-dom";
import MainLayout from "@/components/layout/MainLayout";
import { supabase } from "@/integrations/supabase/client";
import { useTheme } from "@/context/ThemeContext";
import { agenticEndocardChat } from "@/lib/openrouter";
import { formatConvertedPrice, getSelectedCurrency } from "@/lib/currency";
import { ArrowLeft, Send, Volume2, VolumeX, Sparkles, ShoppingBag, MapPin, SlidersHorizontal, Loader2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";

interface SettingAction {
  label: string;
  key: string;
}

interface AgentMessage {
  id: string;
  text: string;
  isUser: boolean;
  modelBadge?: string;
  products?: any[];
  posts?: any[];
  settings?: SettingAction[];
}

const Endocard = () => {
  const navigate = useNavigate();
  const { setTheme, setAccentPalette } = useTheme();
  const [messages, setMessages] = useState<AgentMessage[]>([]);
  const [input, setInput] = useState("");
  const [isTyping, setIsTyping] = useState(false);
  const [isMuted, setIsMuted] = useState(false); // Voice Narration ON by default
  const [promos, setPromos] = useState<any[]>([]);
  const [apiConfig, setApiConfig] = useState<{ key: string; freeModel: string; paidModel: string }>({
    key: "",
    freeModel: "openrouter/free",
    paidModel: "",
  });
  const [productsPool, setProductsPool] = useState<any[]>([]);
  const [postsPool, setPostsPool] = useState<any[]>([]);
  const bottomRef = useRef<HTMLDivElement>(null);
  const currency = getSelectedCurrency();

  const speak = (text: string) => {
    if (isMuted || typeof window === "undefined" || !("speechSynthesis" in window)) return;
    try {
      window.speechSynthesis.cancel();
      const utter = new SpeechSynthesisUtterance(text.replace(/[*#`]/g, ""));
      utter.rate = 1.02;
      window.speechSynthesis.speak(utter);
    } catch {
      // ignore
    }
  };

  useEffect(() => {
    return () => {
      if (typeof window !== "undefined" && "speechSynthesis" in window) {
        window.speechSynthesis.cancel();
      }
    };
  }, []);

  useEffect(() => {
    (async () => {
      try {
        const { data: keys } = await supabase.from("api_keys").select("*").eq("id", 1).maybeSingle();
        if (keys) {
          setApiConfig({
            key: keys.openrouter_key || "",
            freeModel: keys.free_model || "openrouter/free",
            paidModel: keys.paid_model || "",
          });
        }
      } catch {}

      try {
        const { data: promoData } = await supabase.from("promotional_cards").select("*").eq("active", true);
        if (promoData) {
          const now = Date.now();
          setPromos(promoData.filter((c: any) => !c.expires_at || new Date(c.expires_at).getTime() > now));
        }
      } catch {}

      try {
        const { data: prods } = await supabase.from("products").select("*").limit(40);
        if (prods) setProductsPool(prods);
      } catch {}

      try {
        const { data: posts } = await supabase.from("posts").select("*").order("created_at", { ascending: false }).limit(30);
        if (posts) setPostsPool(posts);
      } catch {}
    })();
  }, []);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth" });
  }, [messages, isTyping]);

  const executeSetting = (action: SettingAction) => {
    if (action.key === "dark") setTheme("dark");
    else if (action.key === "light") setTheme("light");
    else if (action.key === "navy") setAccentPalette("navy");
    else if (action.key === "settings") navigate("/settings");
    else if (action.key === "cascadea") navigate("/cascadea");
  };

  const handleSend = async (rawText?: string) => {
    const q = (rawText ?? input).trim();
    if (!q || isTyping) return;
    if (typeof window !== "undefined" && "speechSynthesis" in window) window.speechSynthesis.cancel();

    setMessages((prev) => [...prev, { id: String(Date.now()), text: q, isUser: true }]);
    setInput("");
    setIsTyping(true);

    const lower = q.toLowerCase();
    const words = lower.split(/[\s,?!]+/).filter((w) => w.length >= 3);

    // 1. Agentic Cascadea product matching
    const isShop = ["buy", "shop", "product", "price", "cheap", "deal", "phone", "laptop", "shoe", "cascadea", "find", "recommend", "budget"].some((k) =>
      lower.includes(k)
    );
    let matchedProducts: any[] = [];
    if (isShop || words.length > 0) {
      const hits = productsPool.filter((p) =>
        words.some(
          (w) =>
            (p.name || p.title || "").toLowerCase().includes(w) ||
            (p.description || "").toLowerCase().includes(w) ||
            (p.main_category || p.category || "").toLowerCase().includes(w)
        )
      );
      matchedProducts = hits.length > 0 ? hits.slice(0, 4) : isShop ? productsPool.slice(0, 4) : [];
    }

    // 2. Agentic Echoes event/post matching
    const isEcho = ["event", "echo", "post", "news", "happening", "concert", "meetup", "community", "pulse", "trend"].some((k) =>
      lower.includes(k)
    );
    let matchedPosts: any[] = [];
    if (isEcho) {
      const hits = postsPool.filter((p) =>
        words.some((w) => (p.content || "").toLowerCase().includes(w) || (p.location || "").toLowerCase().includes(w))
      );
      matchedPosts = hits.length > 0 ? hits.slice(0, 3) : postsPool.slice(0, 3);
    }

    // 3. Agentic Settings actions
    const settingActions: SettingAction[] = [];
    if (lower.includes("dark")) settingActions.push({ label: "Enable Dark Mode", key: "dark" });
    if (lower.includes("light")) settingActions.push({ label: "Enable Light Mode", key: "light" });
    if (lower.includes("accent") || lower.includes("color") || lower.includes("navy")) settingActions.push({ label: "Apply Deep Navy (#1D3557)", key: "navy" });
    if (lower.includes("setting") || lower.includes("privacy") || lower.includes("currency") || lower.includes("language")) {
      settingActions.push({ label: "Open Settings", key: "settings" });
    }

    const catalogContext = matchedProducts
      .map((p) => `- ${p.name || p.title} (${formatConvertedPrice(p.current_price ?? p.price ?? 0, p.currency, currency)})`)
      .join("\n");
    const echoesContext = matchedPosts.map((p) => `- ${(p.content || "Echo media").slice(0, 90)}`).join("\n");
    const settingsContext = `Dark/Light mode, Accent Palettes (Forest, Navy #1D3557, Ocean, Purple, Sunset, Crimson), Currency (${currency}), Privacy Mode`;

    let reply = "Please configure your OpenRouter API key in Admin Dashboard → API Keys to enable live Endocard AI.";
    let badge = "No API Key";

    if (apiConfig.key) {
      const res = await agenticEndocardChat({
        prompt: q,
        apiKey: apiConfig.key,
        freeModel: apiConfig.freeModel,
        paidModel: apiConfig.paidModel,
        catalogContext,
        echoesContext,
        settingsContext,
      });
      reply = res.reply;
      badge = res.modelBadge;
    }

    setMessages((prev) => [
      ...prev,
      {
        id: String(Date.now() + 1),
        text: reply,
        isUser: false,
        modelBadge: badge,
        products: matchedProducts,
        posts: matchedPosts,
        settings: settingActions,
      },
    ]);
    setIsTyping(false);
    speak(reply);
  };

  return (
    <MainLayout>
      <div className="max-w-4xl mx-auto h-[calc(100vh-5rem)] flex flex-col px-4 py-4">
        {/* Header */}
        <div className="flex items-center justify-between pb-3 border-b border-border">
          <div className="flex items-center gap-3">
            <Button variant="ghost" size="icon" onClick={() => navigate(-1)} className="rounded-full">
              <ArrowLeft size={18} />
            </Button>
            <div>
              <h1 className="text-lg font-black tracking-tight flex items-center gap-2">
                <Sparkles size={18} className="text-primary" /> Endocard Virtual Companion
              </h1>
              <p className="text-[11px] text-muted-foreground">Agentic Shopping, Echoes Discovery & Settings Helper</p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <Button
              variant="outline"
              size="icon"
              onClick={() => {
                setIsMuted((m) => {
                  const next = !m;
                  if (next && "speechSynthesis" in window) window.speechSynthesis.cancel();
                  return next;
                });
              }}
              className="rounded-full"
              title={isMuted ? "Unmute Voice Narrator" : "Mute Voice Narrator"}
            >
              {isMuted ? <VolumeX size={18} /> : <Volume2 size={18} className="text-primary" />}
            </Button>
            <Button variant="outline" onClick={() => navigate("/cascadea")} className="rounded-full text-xs font-bold gap-1.5">
              <ShoppingBag size={14} /> Cascadea
            </Button>
          </div>
        </div>

        {/* Admin Curated Featured Promotions */}
        {promos.length > 0 && (
          <div className="py-3 flex gap-3 overflow-x-auto no-scrollbar shrink-0">
            {promos.map((card) => (
              <div
                key={card.id}
                onClick={() => {
                  if (Array.isArray(card.product_ids) && card.product_ids.length > 1) {
                    navigate(`/promotions/${card.id}`, { state: card });
                  } else if (card.link?.startsWith("product:")) {
                    navigate(`/marketplace/${card.link.replace("product:", "")}`);
                  } else if (card.link?.startsWith("profile:")) {
                    navigate(`/profile/${card.link.replace("profile:", "")}`);
                  } else {
                    navigate("/cascadea");
                  }
                }}
                className="relative w-56 h-24 rounded-2xl overflow-hidden shrink-0 border border-border cursor-pointer group"
              >
                <img src={card.image_url} alt={card.title} className="w-full h-full object-cover group-hover:scale-105 transition-transform" />
                <div className="absolute inset-x-0 bottom-0 bg-black/65 px-3 py-1.5 text-white text-xs font-bold truncate">
                  {card.title}
                </div>
              </div>
            ))}
          </div>
        )}

        {/* Messages */}
        <div className="flex-1 overflow-y-auto py-4 space-y-4 no-scrollbar">
          {messages.length === 0 ? (
            <div className="h-full flex flex-col items-center justify-center text-center space-y-4 px-4">
              <div className="w-16 h-16 rounded-full bg-primary/12 text-primary flex items-center justify-center">
                <Sparkles size={30} />
              </div>
              <h2 className="text-xl font-black">How can Endocard help you today?</h2>
              <p className="text-sm text-muted-foreground max-w-md">
                I can find products on Cascadea, discover events on Echoes, or update your EyeField settings — with voice narration on by default.
              </p>
              <div className="flex flex-wrap justify-center gap-2 pt-2">
                {[
                  "Find best deals on Cascadea",
                  "Search events in Echoes",
                  "Switch to Dark Mode",
                  "Apply Deep Navy accent color",
                ].map((prompt) => (
                  <button
                    key={prompt}
                    onClick={() => handleSend(prompt)}
                    className="px-4 py-2 rounded-full bg-card border border-border hover:border-primary text-xs font-bold transition-colors"
                  >
                    {prompt}
                  </button>
                ))}
              </div>
            </div>
          ) : (
            messages.map((msg) => (
              <div key={msg.id} className={`flex flex-col ${msg.isUser ? "items-end" : "items-start"} gap-2`}>
                <div
                  className={`max-w-[85%] rounded-[22px] px-4 py-3 text-sm leading-relaxed ${
                    msg.isUser
                      ? "bg-primary text-primary-foreground rounded-br-md"
                      : "bg-card border border-border text-foreground rounded-bl-md"
                  }`}
                >
                  <p className="whitespace-pre-wrap">{msg.text}</p>
                  {!msg.isUser && msg.modelBadge && (
                    <span className="block mt-1.5 text-[10px] font-bold text-muted-foreground">{msg.modelBadge}</span>
                  )}
                </div>

                {/* Clickable Cascadea Product Cards */}
                {msg.products && msg.products.length > 0 && (
                  <div className="flex gap-2.5 overflow-x-auto max-w-full pb-1 no-scrollbar">
                    {msg.products.map((p) => (
                      <div
                        key={p.id}
                        onClick={() => navigate(`/marketplace/${p.id}`)}
                        className="w-40 shrink-0 rounded-2xl overflow-hidden bg-card border border-border shadow-sm cursor-pointer hover:border-[#FF9800] transition-colors"
                      >
                        <img
                          src={p.media_urls?.[0] || p.image_url || "/placeholder.svg"}
                          alt={p.name || p.title}
                          className="w-full h-24 object-cover"
                        />
                        <div className="p-2.5">
                          <p className="text-xs font-bold truncate">{p.name || p.title}</p>
                          <p className="text-[11px] font-black text-[#FF9800]">
                            {formatConvertedPrice(p.current_price ?? p.price ?? 0, p.currency, currency)}
                          </p>
                        </div>
                      </div>
                    ))}
                  </div>
                )}

                {/* Clickable Echoes Event Cards */}
                {msg.posts && msg.posts.length > 0 && (
                  <div className="space-y-2 w-full max-w-md">
                    {msg.posts.map((post) => (
                      <div
                        key={post.id}
                        onClick={() => navigate("/echo")}
                        className="p-3 rounded-2xl bg-card border border-border cursor-pointer hover:border-primary transition-colors"
                      >
                        <p className="text-xs font-medium line-clamp-2">{post.content || "Echoes Media Post"}</p>
                        {post.location && (
                          <p className="text-[11px] text-primary font-semibold mt-1 inline-flex items-center gap-1">
                            <MapPin size={11} /> {post.location}
                          </p>
                        )}
                      </div>
                    ))}
                  </div>
                )}

                {/* 1-Tap Settings Action Chips */}
                {msg.settings && msg.settings.length > 0 && (
                  <div className="flex flex-wrap gap-2">
                    {msg.settings.map((act) => (
                      <Button
                        key={act.key}
                        size="sm"
                        variant="outline"
                        onClick={() => executeSetting(act)}
                        className="rounded-full text-xs font-bold gap-1.5"
                      >
                        <SlidersHorizontal size={12} /> {act.label}
                      </Button>
                    ))}
                  </div>
                )}
              </div>
            ))
          )}
          {isTyping && (
            <div className="inline-flex items-center gap-2 text-xs text-muted-foreground font-semibold">
              <Loader2 size={14} className="animate-spin" /> Endocard is thinking...
            </div>
          )}
          <div ref={bottomRef} />
        </div>

        {/* Input */}
        <form
          onSubmit={(e) => {
            e.preventDefault();
            handleSend();
          }}
          className="pt-2 flex items-center gap-2"
        >
          <Input
            value={input}
            onChange={(e) => setInput(e.target.value)}
            placeholder="Ask Endocard to shop Cascadea, find Echoes events, or change settings..."
            className="h-12 rounded-full bg-card px-5"
          />
          <Button type="submit" disabled={!input.trim() || isTyping} size="icon" className="h-12 w-12 rounded-full shrink-0">
            <Send size={18} />
          </Button>
        </form>
      </div>
    </MainLayout>
  );
};

export default Endocard;
