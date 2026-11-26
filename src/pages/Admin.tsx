"use client";

import React, { useEffect, useMemo, useState } from "react";
import { useNavigate } from "react-router-dom";
import MainLayout from "@/components/layout/MainLayout";
import { useUser } from "@/context/UserContext";
import { isAdminEmail } from "@/lib/adminAccess";
import { EYEFIELD_BADGES, UserBadgeChip } from "@/lib/badges";
import { testOpenRouterApi } from "@/lib/openrouter";
import { supabase } from "@/integrations/supabase/client";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Card, CardContent } from "@/components/ui/card";
import { Dialog, DialogContent, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Switch } from "@/components/ui/switch";
import { toast } from "sonner";
import {
  ShieldAlert, BarChart3, Users, Megaphone, Package, Wallet,
  SlidersHorizontal, KeyRound, Flag, Trash2, Award, CheckCircle2, Loader2, ArrowLeft, Smartphone, Mail
} from "lucide-react";

type AdminTab = "stats" | "users" | "testers" | "promos" | "content" | "reports" | "kope" | "controls" | "api";

const PLAY_STORE_TESTER_URL = "https://play.google.com/store/apps/details?id=com.nephclick.eyefield";

function buildTesterMailto(email: string): string {
  const subject = "App Tester";
  const body =
    `Hello! You have been added as an official EyeField App Tester. Download and test the app on Google Play here: ${PLAY_STORE_TESTER_URL} — Thank you for your feedback!\n\n` +
    `Bonjour ! Vous avez été ajouté(e) comme testeur officiel de l'application EyeField. Téléchargez et testez l'application sur Google Play ici : ${PLAY_STORE_TESTER_URL} — Merci pour votre retour !`;
  return `mailto:${encodeURIComponent(email)}?subject=${encodeURIComponent(subject)}&body=${encodeURIComponent(body)}`;
}

const DURATION_OPTIONS = [
  { hrs: 6, label: "6h" },
  { hrs: 12, label: "12h" },
  { hrs: 24, label: "24h" },
  { hrs: 72, label: "3 Days" },
  { hrs: 168, label: "7 Days" },
  { hrs: 720, label: "30 Days" },
  { hrs: 0, label: "No Limit" },
];

const Admin = () => {
  const navigate = useNavigate();
  const { user } = useUser();
  const [tab, setTab] = useState<AdminTab>("stats");
  const [loading, setLoading] = useState(true);

  const [profiles, setProfiles] = useState<any[]>([]);
  const [products, setProducts] = useState<any[]>([]);
  const [posts, setPosts] = useState<any[]>([]);
  const [pulses, setPulses] = useState<any[]>([]);
  const [visits, setVisits] = useState<any[]>([]);
  const [promoCards, setPromoCards] = useState<any[]>([]);
  const [endocardPromos, setEndocardPromos] = useState<any[]>([]);
  const [kopeCompanies, setKopeCompanies] = useState<any[]>([]);
  const [kopeIndividuals, setKopeIndividuals] = useState<any[]>([]);
  const [reports, setReports] = useState<any[]>([]);
  const [testers, setTesters] = useState<any[]>([]);

  // Users tab state
  const [userSearch, setUserSearch] = useState("");
  const [badgeUser, setBadgeUser] = useState<any | null>(null);

  // Multi-product Promo Builder state
  const [promoTitle, setPromoTitle] = useState("");
  const [promoImageUrl, setPromoImageUrl] = useState("");
  const [promoSearch, setPromoSearch] = useState("");
  const [selectedProdIds, setSelectedProdIds] = useState<string[]>([]);
  const [durationHrs, setDurationHrs] = useState(24);
  const [toCascadea, setToCascadea] = useState(true);
  const [toEndocard, setToEndocard] = useState(true);
  const [toLimited, setToLimited] = useState(true);
  const [publishingPromo, setPublishingPromo] = useState(false);

  // API Keys tab state
  const [openRouterKey, setOpenRouterKey] = useState("");
  const [freeModel, setFreeModel] = useState("openrouter/free");
  const [paidModel, setPaidModel] = useState("");
  const [googleApiKey, setGoogleApiKey] = useState("");
  const [testingApi, setTestingApi] = useState(false);
  const [apiTestResult, setApiTestResult] = useState<{ ok: boolean; message: string } | null>(null);

  // App Controls state
  const [maintenanceMode, setMaintenanceMode] = useState(() => localStorage.getItem("admin_maintenance") === "true");
  const [aiEnabled, setAiEnabled] = useState(() => localStorage.getItem("admin_ai_enabled") !== "false");
  const [globalAnnouncement, setGlobalAnnouncement] = useState(() => localStorage.getItem("admin_announcement") || "");

  const isAdmin = isAdminEmail(user?.email);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [pRes, prodRes, postRes, pulseRes, visitRes, pcRes, ecRes, kcRes, kiRes, repRes, keyRes, testerRes] = await Promise.all([
        supabase.from("profiles").select("*").order("created_at", { ascending: false }),
        supabase.from("products").select("*").order("created_at", { ascending: false }),
        supabase.from("posts").select("*").order("created_at", { ascending: false }),
        supabase.from("pulses").select("*").order("created_at", { ascending: false }),
        supabase.from("app_visits").select("*"),
        supabase.from("promo_cards").select("*").order("created_at", { ascending: false }),
        supabase.from("promotional_cards").select("*"),
        supabase.from("kope_companies").select("*").order("created_at", { ascending: false }),
        supabase.from("kope_individuals").select("*").order("created_at", { ascending: false }),
        supabase.from("post_reports").select("*").order("created_at", { ascending: false }),
        supabase.from("api_keys").select("*").eq("id", 1).maybeSingle(),
        supabase.from("tester_signups").select("*").order("created_at", { ascending: false }),
      ]);
      if (pRes.data) setProfiles(pRes.data);
      if (prodRes.data) setProducts(prodRes.data);
      if (postRes.data) setPosts(postRes.data);
      if (pulseRes.data) setPulses(pulseRes.data);
      if (visitRes.data) setVisits(visitRes.data);
      if (pcRes.data) setPromoCards(pcRes.data);
      if (ecRes.data) setEndocardPromos(ecRes.data);
      if (kcRes.data) setKopeCompanies(kcRes.data);
      if (kiRes.data) setKopeIndividuals(kiRes.data);
      if (repRes.data) setReports(repRes.data);
      if (testerRes.data) setTesters(testerRes.data);
      if (keyRes.data) {
        setOpenRouterKey(keyRes.data.openrouter_key || "");
        setFreeModel(keyRes.data.free_model || "openrouter/free");
        setPaidModel(keyRes.data.paid_model || "");
        setGoogleApiKey(keyRes.data.google_api_key || "");
      }
    } catch {
      // partial tables ok
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    if (isAdmin) loadAll();
  }, [isAdmin]);

  const stats = useMemo(() => {
    const now = Date.now();
    const day = 86_400_000;
    const qualified = visits.filter((v) => (v.duration_seconds ?? 60) >= 60);
    const today = qualified.filter((v) => v.created_at && now - new Date(v.created_at).getTime() <= day).length;
    const returningVisits = qualified.filter((v) => v.is_returning);
    const returningUnique = new Set(returningVisits.map((v) => v.user_id).filter(Boolean)).size;
    const newUsers7d = profiles.filter((p) => p.created_at && now - new Date(p.created_at).getTime() <= 7 * day).length;
    const badged = profiles.filter((p) => !!p.badge).length;
    return {
      totalVisits: qualified.length,
      visitsToday: today,
      returningVisits: returningVisits.length,
      returningUnique,
      newUsers7d,
      badged,
    };
  }, [visits, profiles]);

  if (!isAdmin) {
    return (
      <MainLayout>
        <div className="min-h-[70vh] flex flex-col items-center justify-center text-center p-6 space-y-4">
          <div className="w-16 h-16 rounded-full bg-destructive/15 text-destructive flex items-center justify-center">
            <ShieldAlert size={32} />
          </div>
          <h1 className="text-2xl font-black">Admin Access Restricted</h1>
          <p className="text-sm text-muted-foreground max-w-sm">
            Only verified EyeField administrators can access the Admin Control Center.
          </p>
          <Button onClick={() => navigate("/")} className="rounded-full font-bold">
            Return Home
          </Button>
        </div>
      </MainLayout>
    );
  }

  const handleAssignBadge = async (userId: string, badge: string | null) => {
    const { error } = await supabase.from("profiles").update({ badge }).eq("id", userId);
    if (error) {
      toast.error("Failed to update badge. Make sure profiles.badge SQL was run.");
    } else {
      setProfiles((prev) => prev.map((p) => (p.id === userId ? { ...p, badge } : p)));
      toast.success(badge ? `Badge "${badge}" assigned!` : "Badge removed");
    }
    setBadgeUser(null);
  };

  const handlePublishPromo = async () => {
    if (selectedProdIds.length === 0) {
      toast.error("Select at least one product to promote.");
      return;
    }
    setPublishingPromo(true);
    try {
      const chosenProds = products.filter((p) => selectedProdIds.includes(p.id));
      const primary = chosenProds[0];
      const finalTitle = promoTitle.trim() || (chosenProds.length > 1 ? `${primary.name || primary.title} + ${chosenProds.length - 1} More Deals` : (primary.name || primary.title));
      const finalImg = promoImageUrl.trim() || primary.media_urls?.[0] || primary.image_url || "";
      const expiresAt = durationHrs > 0 ? new Date(Date.now() + durationHrs * 3_600_000).toISOString() : null;

      if (toLimited) {
        await Promise.all(selectedProdIds.map((pid) => supabase.from("products").update({ is_limited_edition: true }).eq("id", pid)));
      }
      if (toCascadea) {
        await supabase.from("promo_cards").insert({
          title: finalTitle,
          image_url: finalImg,
          product_id: primary.id,
          product_ids: selectedProdIds,
          country: "Global",
          expires_at: expiresAt,
        });
      }
      if (toEndocard) {
        await supabase.from("promotional_cards").insert({
          title: finalTitle,
          image_url: finalImg,
          link: `product:${primary.id}`,
          active: true,
          product_ids: selectedProdIds,
          expires_at: expiresAt,
        });
      }
      toast.success("Promotion campaign published!");
      setPromoTitle("");
      setPromoImageUrl("");
      setSelectedProdIds([]);
      loadAll();
    } catch {
      toast.error("Failed to publish promotion.");
    } finally {
      setPublishingPromo(false);
    }
  };

  const handleSaveApiKeys = async () => {
    const { error } = await supabase.from("api_keys").upsert({
      id: 1,
      openrouter_key: openRouterKey.trim() || null,
      free_model: freeModel.trim() || "openrouter/free",
      paid_model: paidModel.trim() || null,
      google_api_key: googleApiKey.trim() || null,
    });
    if (error) toast.error("Failed to save API keys.");
    else toast.success("OpenRouter & API keys saved!");
  };

  const runApiTest = async (modelToTest: string) => {
    setTestingApi(true);
    setApiTestResult(null);
    const res = await testOpenRouterApi(openRouterKey, modelToTest);
    setApiTestResult(res);
    setTestingApi(false);
  };

  const tabs: { id: AdminTab; label: string; icon: React.ElementType }[] = [
    { id: "stats", label: "Stats & Visits", icon: BarChart3 },
    { id: "users", label: "Users & Badges", icon: Users },
    { id: "testers", label: `Testers (${testers.length})`, icon: Smartphone },
    { id: "promos", label: "Promotions", icon: Megaphone },
    { id: "content", label: "Content & Banners", icon: Package },
    { id: "reports", label: "Reports", icon: Flag },
    { id: "kope", label: "Kope Leads", icon: Wallet },
    { id: "controls", label: "App Controls", icon: SlidersHorizontal },
    { id: "api", label: "OpenRouter API", icon: KeyRound },
  ];

  return (
    <MainLayout>
      <div className="max-w-6xl mx-auto px-4 py-6 pb-24 space-y-6">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-3">
            <Button variant="ghost" size="icon" onClick={() => navigate(-1)} className="rounded-full bg-card border border-border">
              <ArrowLeft size={18} />
            </Button>
            <div>
              <h1 className="text-2xl font-black tracking-tight">Admin Control Center</h1>
              <p className="text-xs text-muted-foreground">Signed in as {user?.email}</p>
            </div>
          </div>
          <Button variant="outline" size="sm" onClick={loadAll} className="rounded-full font-bold">
            Refresh
          </Button>
        </div>

        {/* 8-Tab Pill Navigation */}
        <div className="flex items-center gap-2 overflow-x-auto no-scrollbar pb-1">
          {tabs.map((t) => {
            const Icon = t.icon;
            const active = tab === t.id;
            return (
              <button
                key={t.id}
                onClick={() => setTab(t.id)}
                className={`inline-flex items-center gap-2 px-4 py-2.5 rounded-full text-xs font-bold whitespace-nowrap transition-all ${
                  active
                    ? "bg-primary text-primary-foreground shadow-sm"
                    : "bg-card border border-border text-muted-foreground hover:text-foreground"
                }`}
              >
                <Icon size={14} /> {t.label}
              </button>
            );
          })}
        </div>

        {loading ? (
          <div className="py-20 flex justify-center">
            <Loader2 className="animate-spin text-primary" size={28} />
          </div>
        ) : (
          <>
            {/* 1. STATS & >=1 MIN VISITS */}
            {tab === "stats" && (
              <div className="space-y-6">
                <p className="text-xs text-muted-foreground font-medium">
                  Qualified Visit Rule: Only sessions where a user stays at least <strong>1 continuous minute</strong> in EyeField are counted.
                </p>
                <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                  {[
                    { title: "Qualified Visits", value: stats.totalVisits, sub: "≥ 1 min total", color: "text-primary" },
                    { title: "Visits Today", value: stats.visitsToday, sub: "Last 24 hours", color: "text-emerald-600" },
                    { title: "Returning Users", value: stats.returningUnique, sub: `${stats.returningVisits} return sessions`, color: "text-purple-600" },
                    { title: "New Users (7d)", value: stats.newUsers7d, sub: `${profiles.length} total users`, color: "text-[#FF9800]" },
                  ].map((kpi) => (
                    <Card key={kpi.title} className="rounded-[24px] border-border bg-card shadow-sm">
                      <CardContent className="p-5">
                        <p className="text-xs font-bold text-muted-foreground">{kpi.title}</p>
                        <p className={`text-3xl font-black mt-1 ${kpi.color}`}>{kpi.value}</p>
                        <p className="text-[11px] text-muted-foreground mt-1">{kpi.sub}</p>
                      </CardContent>
                    </Card>
                  ))}
                </div>
                <Card className="rounded-[24px] border-border bg-card shadow-sm">
                  <CardContent className="p-6 grid grid-cols-2 sm:grid-cols-4 gap-4 text-center">
                    <div>
                      <p className="text-2xl font-black">{profiles.length}</p>
                      <p className="text-xs text-muted-foreground font-semibold">Total Users</p>
                    </div>
                    <div>
                      <p className="text-2xl font-black text-primary">{stats.badged}</p>
                      <p className="text-xs text-muted-foreground font-semibold">Badged Users</p>
                    </div>
                    <div>
                      <p className="text-2xl font-black">{posts.length}</p>
                      <p className="text-xs text-muted-foreground font-semibold">Echoes Posts</p>
                    </div>
                    <div>
                      <p className="text-2xl font-black text-[#FF9800]">{products.length}</p>
                      <p className="text-xs text-muted-foreground font-semibold">Cascadea Products</p>
                    </div>
                  </CardContent>
                </Card>
              </div>
            )}

            {/* 2. USERS & BADGES */}
            {tab === "users" && (
              <div className="space-y-4">
                <Input
                  value={userSearch}
                  onChange={(e) => setUserSearch(e.target.value)}
                  placeholder="Search users by name, @username, or email..."
                  className="h-12 rounded-2xl bg-card"
                />
                <div className="space-y-2.5">
                  {profiles
                    .filter((p) => {
                      const q = userSearch.trim().toLowerCase();
                      if (!q) return true;
                      return (
                        (p.full_name || "").toLowerCase().includes(q) ||
                        (p.username || "").toLowerCase().includes(q) ||
                        (p.email || "").toLowerCase().includes(q)
                      );
                    })
                    .map((p) => (
                      <Card key={p.id} className="rounded-[20px] border-border bg-card">
                        <CardContent className="p-4 flex flex-wrap items-center justify-between gap-3">
                          <div>
                            <div className="flex items-center gap-2">
                              <span className="font-bold">{p.full_name || p.username || "User"}</span>
                              <UserBadgeChip badge={p.badge} showLabel />
                            </div>
                            <p className="text-xs text-muted-foreground">{p.email}</p>
                          </div>
                          <div className="flex items-center gap-2">
                            <Button variant="outline" size="sm" onClick={() => setBadgeUser(p)} className="rounded-full gap-1.5 font-bold">
                              <Award size={14} /> {p.badge ? "Edit Badge" : "Give Badge"}
                            </Button>
                            <Button
                              variant="ghost"
                              size="sm"
                              onClick={async () => {
                                const next = p.status === "suspended" ? "active" : "suspended";
                                await supabase.from("profiles").update({ status: next }).eq("id", p.id);
                                toast.success(`User ${next}`);
                                loadAll();
                              }}
                              className="rounded-full text-xs font-bold"
                            >
                              {p.status === "suspended" ? "Unsuspend" : "Suspend"}
                            </Button>
                          </div>
                        </CardContent>
                      </Card>
                    ))}
                </div>
              </div>
            )}

            {/* 2B. APP TESTERS */}
            {tab === "testers" && (
              <div className="space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <div>
                    <h2 className="text-lg font-black">App Testers ({testers.length})</h2>
                    <p className="text-xs text-muted-foreground">
                      Tap any tester's email to send them the Play Store link with the bilingual EN/FR invite.
                    </p>
                  </div>
                </div>
                {testers.length === 0 ? (
                  <Card className="rounded-[24px] border-border">
                    <CardContent className="p-10 text-center text-sm text-muted-foreground">
                      No tester signups yet. Share <strong>/joineyefieldtester</strong> to start collecting testers!
                    </CardContent>
                  </Card>
                ) : (
                  <div className="space-y-2.5">
                    {testers.map((t) => (
                      <Card key={t.id} className="rounded-[20px] border-border bg-card">
                        <CardContent className="p-4 flex flex-wrap items-center justify-between gap-3">
                          <div className="space-y-1 min-w-0">
                            <div className="flex items-center gap-2">
                              <span className="px-2.5 py-0.5 rounded-full bg-[#1D3557] text-white text-[10px] font-black uppercase">
                                {t.platform || "android"}
                              </span>
                              <a
                                href={buildTesterMailto(t.email)}
                                className="font-bold text-sm text-primary hover:underline truncate"
                              >
                                {t.email}
                              </a>
                            </div>
                            <p className="text-xs text-muted-foreground">
                              WhatsApp: <span className="font-semibold text-foreground">{t.whatsapp_number}</span>
                              {t.created_at ? ` · ${new Date(t.created_at).toLocaleString()}` : ""}
                            </p>
                          </div>
                          <div className="flex items-center gap-2">
                            <a
                              href={buildTesterMailto(t.email)}
                              className="inline-flex items-center gap-1.5 px-4 py-2 rounded-full bg-[#1D3557] hover:bg-[#152843] text-white text-xs font-bold transition-colors"
                            >
                              <Mail size={14} /> Send Play Store Link
                            </a>
                            <Button
                              variant="ghost"
                              size="icon"
                              className="rounded-full text-destructive"
                              onClick={async () => {
                                await supabase.from("tester_signups").delete().eq("id", t.id);
                                setTesters((prev) => prev.filter((x) => x.id !== t.id));
                                toast.success("Tester removed");
                              }}
                            >
                              <Trash2 size={15} />
                            </Button>
                          </div>
                        </CardContent>
                      </Card>
                    ))}
                  </div>
                )}
              </div>
            )}

            {/* 3. MULTI-PRODUCT PROMOTIONS & AUTO-EXPIRY */}
            {tab === "promos" && (
              <Card className="rounded-[26px] border-border bg-card shadow-sm">
                <CardContent className="p-6 space-y-4">
                  <h2 className="text-lg font-black">Create Multi-Product Promotion Banner</h2>
                  <Input
                    value={promoTitle}
                    onChange={(e) => setPromoTitle(e.target.value)}
                    placeholder="Campaign Title (e.g. Weekend Tech Flash Deals)"
                    className="h-11 rounded-2xl"
                  />
                  <Input
                    value={promoImageUrl}
                    onChange={(e) => setPromoImageUrl(e.target.value)}
                    placeholder="Optional Custom Banner Image URL (reuses product photo if blank)"
                    className="h-11 rounded-2xl"
                  />
                  <div className="space-y-2">
                    <p className="text-xs font-bold">Display Duration (auto-deletes after expiry):</p>
                    <div className="flex flex-wrap gap-2">
                      {DURATION_OPTIONS.map((d) => (
                        <button
                          key={d.hrs}
                          type="button"
                          onClick={() => setDurationHrs(d.hrs)}
                          className={`px-3.5 py-1.5 rounded-full text-xs font-bold transition-colors ${
                            durationHrs === d.hrs ? "bg-primary text-primary-foreground" : "bg-secondary text-foreground"
                          }`}
                        >
                          {d.label}
                        </button>
                      ))}
                    </div>
                  </div>
                  <div className="flex flex-wrap gap-4 text-xs font-bold">
                    <label className="inline-flex items-center gap-2 cursor-pointer">
                      <input type="checkbox" checked={toCascadea} onChange={(e) => setToCascadea(e.target.checked)} /> Cascadea Full-Width Carousel
                    </label>
                    <label className="inline-flex items-center gap-2 cursor-pointer">
                      <input type="checkbox" checked={toEndocard} onChange={(e) => setToEndocard(e.target.checked)} /> Endocard Companion
                    </label>
                    <label className="inline-flex items-center gap-2 cursor-pointer">
                      <input type="checkbox" checked={toLimited} onChange={(e) => setToLimited(e.target.checked)} /> Limited Offer Section
                    </label>
                  </div>
                  <Input
                    value={promoSearch}
                    onChange={(e) => setPromoSearch(e.target.value)}
                    placeholder={`Search products to include (${selectedProdIds.length} selected)...`}
                    className="h-11 rounded-2xl"
                  />
                  <div className="max-h-64 overflow-y-auto space-y-2">
                    {products
                      .filter((p) => !promoSearch.trim() || (p.name || p.title || "").toLowerCase().includes(promoSearch.toLowerCase()))
                      .slice(0, 20)
                      .map((p) => {
                        const checked = selectedProdIds.includes(p.id);
                        return (
                          <div
                            key={p.id}
                            onClick={() =>
                              setSelectedProdIds((prev) => (checked ? prev.filter((x) => x !== p.id) : [...prev, p.id]))
                            }
                            className={`flex items-center gap-3 p-2.5 rounded-2xl border cursor-pointer ${
                              checked ? "border-primary bg-primary/10" : "border-border bg-background"
                            }`}
                          >
                            <input type="checkbox" checked={checked} readOnly />
                            <img src={p.media_urls?.[0] || p.image_url || "/placeholder.svg"} className="w-10 h-10 rounded-xl object-cover" />
                            <div className="min-w-0 flex-1">
                              <p className="text-sm font-bold truncate">{p.name || p.title}</p>
                              <p className="text-xs text-muted-foreground">{p.currency || "USD"} {p.current_price ?? p.price ?? 0}</p>
                            </div>
                          </div>
                        );
                      })}
                  </div>
                  <Button onClick={handlePublishPromo} disabled={publishingPromo || selectedProdIds.length === 0} className="w-full h-12 rounded-full font-bold">
                    {publishingPromo ? "Publishing..." : `Publish Promotion (${selectedProdIds.length} Products)`}
                  </Button>
                </CardContent>
              </Card>
            )}

            {/* 4. CONTENT & ACTIVE BANNERS */}
            {tab === "content" && (
              <div className="space-y-4">
                <h3 className="font-black text-base">Active Cascadea Banners ({promoCards.length})</h3>
                <div className="grid md:grid-cols-2 gap-3">
                  {promoCards.map((c) => (
                    <Card key={c.id} className="rounded-2xl border-border">
                      <CardContent className="p-3.5 flex items-center justify-between gap-3">
                        <div className="flex items-center gap-3 min-w-0">
                          <img src={c.image_url} className="w-16 h-12 rounded-xl object-cover shrink-0" />
                          <div className="min-w-0">
                            <p className="font-bold text-sm truncate">{c.title || "Cascadea Banner"}</p>
                            <p className="text-[11px] text-muted-foreground">
                              {c.expires_at ? `Expires: ${new Date(c.expires_at).toLocaleString()}` : "Permanent"}
                            </p>
                          </div>
                        </div>
                        <Button
                          variant="destructive"
                          size="icon"
                          className="rounded-full shrink-0"
                          onClick={async () => {
                            await supabase.from("promo_cards").delete().eq("id", c.id);
                            setPromoCards((prev) => prev.filter((x) => x.id !== c.id));
                            toast.success("Banner deleted");
                          }}
                        >
                          <Trash2 size={15} />
                        </Button>
                      </CardContent>
                    </Card>
                  ))}
                </div>
                <h3 className="font-black text-base pt-2">Active Endocard Banners ({endocardPromos.length})</h3>
                <div className="grid md:grid-cols-2 gap-3">
                  {endocardPromos.map((c) => (
                    <Card key={c.id} className="rounded-2xl border-border">
                      <CardContent className="p-3.5 flex items-center justify-between gap-3">
                        <p className="font-bold text-sm truncate">{c.title}</p>
                        <Button
                          variant="destructive"
                          size="sm"
                          className="rounded-full"
                          onClick={async () => {
                            await supabase.from("promotional_cards").delete().eq("id", c.id);
                            setEndocardPromos((prev) => prev.filter((x) => x.id !== c.id));
                            toast.success("Endocard banner removed");
                          }}
                        >
                          Remove
                        </Button>
                      </CardContent>
                    </Card>
                  ))}
                </div>
              </div>
            )}

            {/* 5. REPORTS */}
            {tab === "reports" && (
              <div className="space-y-3">
                {reports.length === 0 ? (
                  <p className="text-center py-12 text-muted-foreground">No pending reports.</p>
                ) : (
                  reports.map((r) => (
                    <Card key={r.id} className="rounded-2xl border-border">
                      <CardContent className="p-4 flex items-center justify-between gap-3">
                        <div>
                          <p className="font-bold text-destructive">{r.reason}</p>
                          <p className="text-xs text-muted-foreground">{r.custom_reason || `Post ID: ${r.post_id}`}</p>
                        </div>
                        <Button
                          variant="outline"
                          size="sm"
                          className="rounded-full"
                          onClick={async () => {
                            await supabase.from("post_reports").delete().eq("id", r.id);
                            setReports((prev) => prev.filter((x) => x.id !== r.id));
                            toast.success("Report dismissed");
                          }}
                        >
                          Dismiss
                        </Button>
                      </CardContent>
                    </Card>
                  ))
                )}
              </div>
            )}

            {/* 6. KOPE LEADS */}
            {tab === "kope" && (
              <div className="grid md:grid-cols-2 gap-4">
                <div className="space-y-2.5">
                  <h3 className="font-black">Kope Companies ({kopeCompanies.length})</h3>
                  {kopeCompanies.map((c) => (
                    <Card key={c.id} className="rounded-2xl border-border">
                      <CardContent className="p-4 space-y-1">
                        <p className="font-bold">{c.company_name}</p>
                        <p className="text-xs text-muted-foreground">{c.country}</p>
                        <p className="text-xs">{c.description}</p>
                      </CardContent>
                    </Card>
                  ))}
                </div>
                <div className="space-y-2.5">
                  <h3 className="font-black">Kope Individuals ({kopeIndividuals.length})</h3>
                  {kopeIndividuals.map((i) => (
                    <Card key={i.id} className="rounded-2xl border-border">
                      <CardContent className="p-4 space-y-1">
                        <p className="font-bold">{i.full_name}</p>
                        <p className="text-xs text-muted-foreground">{i.country}</p>
                        <p className="text-xs">{i.description}</p>
                      </CardContent>
                    </Card>
                  ))}
                </div>
              </div>
            )}

            {/* 7. APP CONTROLS */}
            {tab === "controls" && (
              <Card className="rounded-[26px] border-border bg-card">
                <CardContent className="p-6 space-y-5">
                  <div className="flex items-center justify-between">
                    <div>
                      <p className="font-bold">Maintenance Mode</p>
                      <p className="text-xs text-muted-foreground">Pause non-admin writes during upgrades</p>
                    </div>
                    <Switch checked={maintenanceMode} onCheckedChange={setMaintenanceMode} />
                  </div>
                  <div className="flex items-center justify-between">
                    <div>
                      <p className="font-bold">Endocard Virtual Companion</p>
                      <p className="text-xs text-muted-foreground">Enable or pause AI companion access</p>
                    </div>
                    <Switch checked={aiEnabled} onCheckedChange={setAiEnabled} />
                  </div>
                  <Input
                    value={globalAnnouncement}
                    onChange={(e) => setGlobalAnnouncement(e.target.value)}
                    placeholder="Global announcement banner..."
                    className="h-11 rounded-2xl"
                  />
                  <Button
                    onClick={() => {
                      localStorage.setItem("admin_maintenance", String(maintenanceMode));
                      localStorage.setItem("admin_ai_enabled", String(aiEnabled));
                      localStorage.setItem("admin_announcement", globalAnnouncement);
                      toast.success("App controls saved!");
                    }}
                    className="w-full h-12 rounded-full font-bold"
                  >
                    Save App Controls
                  </Button>
                </CardContent>
              </Card>
            )}

            {/* 8. OPENROUTER API KEYS + LIVE TEST */}
            {tab === "api" && (
              <Card className="rounded-[26px] border-border bg-card">
                <CardContent className="p-6 space-y-4">
                  <h2 className="text-lg font-black">OpenRouter AI Configuration (Free + Paid Models)</h2>
                  <div className="space-y-1.5">
                    <label className="text-xs font-bold">OpenRouter API Key</label>
                    <Input value={openRouterKey} onChange={(e) => setOpenRouterKey(e.target.value)} placeholder="sk-or-v1-..." className="h-11 rounded-2xl" />
                  </div>
                  <div className="grid md:grid-cols-2 gap-4">
                    <div className="space-y-1.5">
                      <label className="text-xs font-bold">Free Model (everyday chat)</label>
                      <Input value={freeModel} onChange={(e) => setFreeModel(e.target.value)} placeholder="openrouter/free" className="h-11 rounded-2xl" />
                    </div>
                    <div className="space-y-1.5">
                      <label className="text-xs font-bold">Paid / Pro Model (agentic shopping & comparisons)</label>
                      <Input value={paidModel} onChange={(e) => setPaidModel(e.target.value)} placeholder="google/gemini-2.5-flash" className="h-11 rounded-2xl" />
                    </div>
                  </div>
                  <div className="flex flex-wrap gap-3">
                    <Button
                      variant="outline"
                      disabled={testingApi || !openRouterKey.trim()}
                      onClick={() => runApiTest(freeModel)}
                      className="rounded-full font-bold"
                    >
                      {testingApi ? "Testing..." : "Test Free API"}
                    </Button>
                    <Button
                      variant="outline"
                      disabled={testingApi || !openRouterKey.trim() || !paidModel.trim()}
                      onClick={() => runApiTest(paidModel)}
                      className="rounded-full font-bold"
                    >
                      Test Paid API
                    </Button>
                  </div>
                  {apiTestResult && (
                    <div
                      className={`p-3.5 rounded-2xl text-xs font-bold flex items-center gap-2 ${
                        apiTestResult.ok ? "bg-emerald-500/15 text-emerald-700 dark:text-emerald-300" : "bg-destructive/15 text-destructive"
                      }`}
                    >
                      <CheckCircle2 size={16} />
                      <span>{apiTestResult.message}</span>
                    </div>
                  )}
                  <div className="space-y-1.5 pt-2">
                    <label className="text-xs font-bold">Google Vision / Search API Key (optional)</label>
                    <Input value={googleApiKey} onChange={(e) => setGoogleApiKey(e.target.value)} placeholder="AIzaSy..." className="h-11 rounded-2xl" />
                  </div>
                  <Button onClick={handleSaveApiKeys} className="w-full h-12 rounded-full font-bold">
                    Save API Configuration
                  </Button>
                </CardContent>
              </Card>
            )}
          </>
        )}
      </div>

      {/* Assign User Badge Modal */}
      <Dialog open={!!badgeUser} onOpenChange={(o) => !o && setBadgeUser(null)}>
        <DialogContent className="rounded-[24px] max-w-md">
          <DialogHeader>
            <DialogTitle className="font-black">Assign Badge — {badgeUser?.full_name || badgeUser?.email}</DialogTitle>
          </DialogHeader>
          <div className="space-y-2.5">
            {EYEFIELD_BADGES.map((b) => {
              const active = badgeUser?.badge === b.id;
              return (
                <button
                  key={b.id}
                  type="button"
                  onClick={() => badgeUser && handleAssignBadge(badgeUser.id, b.id)}
                  className={`w-full text-left p-3.5 rounded-2xl border transition-all ${
                    active ? "border-primary bg-primary/10" : "border-border hover:bg-secondary"
                  }`}
                >
                  <p className="font-bold text-sm" style={{ color: b.color }}>
                    {b.symbol} {b.label}
                  </p>
                  <p className="text-xs text-muted-foreground">{b.privilegeSummary}</p>
                </button>
              );
            })}
            {badgeUser?.badge && (
              <Button variant="ghost" onClick={() => handleAssignBadge(badgeUser.id, null)} className="w-full rounded-full text-destructive font-bold">
                Remove Current Badge
              </Button>
            )}
          </div>
        </DialogContent>
      </Dialog>
    </MainLayout>
  );
};

export default Admin;
