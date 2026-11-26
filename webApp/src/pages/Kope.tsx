"use client";

import React, { useMemo, useState } from "react";
import MainLayout from "@/components/layout/MainLayout";
import { Banknote, ArrowLeft, CheckCircle2, Search } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Card, CardContent } from "@/components/ui/card";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription } from "@/components/ui/dialog";
import { useNavigate } from "react-router-dom";
import { toast } from "sonner";
import { ALL_195_COUNTRIES } from "@/lib/countries";
import { supabase } from "@/integrations/supabase/client";
import { useUser } from "@/context/UserContext";

const GOALS = [
  "Getting more clients",
  "Get more visible on social media",
  "Company Branding",
  "Custom Goal",
];

const Kope = () => {
  const navigate = useNavigate();
  const { user } = useUser();
  const [tab, setTab] = useState<"company" | "individual">("company");
  const [name, setName] = useState("");
  const [email, setEmail] = useState(user?.email || "");
  const [phone, setPhone] = useState("");
  const [country, setCountry] = useState("");
  const [countrySearch, setCountrySearch] = useState("");
  const [showCountryPicker, setShowCountryPicker] = useState(false);
  const [goal, setGoal] = useState(GOALS[0]);
  const [customGoal, setCustomGoal] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [submitted, setSubmitted] = useState(false);
  const [showEyeFieldOne, setShowEyeFieldOne] = useState(false);

  const filteredCountries = useMemo(() => {
    const q = countrySearch.trim().toLowerCase();
    if (!q) return ALL_195_COUNTRIES;
    return ALL_195_COUNTRIES.filter((c) => c.toLowerCase().includes(q));
  }, [countrySearch]);

  const handleApply = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim() || !email.trim()) {
      toast.error("Please fill in your name and email.");
      return;
    }
    setIsSubmitting(true);
    try {
      const finalGoal = goal === "Custom Goal" ? customGoal || "Custom Goal" : goal;
      const desc = `Goal: ${finalGoal} | Email: ${email.trim()} | Phone: ${phone.trim()}`;
      const uid = user?.id || "00000000-0000-0000-0000-000000000000";
      if (tab === "company") {
        await supabase.from("kope_companies").insert({
          user_id: uid,
          company_name: name.trim(),
          country: country || "Not specified",
          description: desc,
        });
      } else {
        await supabase.from("kope_individuals").insert({
          user_id: uid,
          full_name: name.trim(),
          country: country || "Not specified",
          description: desc,
        });
      }
      setSubmitted(true);
      toast.success("Application received! Our Kope team will contact you soon.");
    } catch {
      toast.error("Could not submit right now. Please try again.");
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <MainLayout>
      <div className="max-w-3xl mx-auto px-4 py-6 pb-24 space-y-6">
        <div className="flex items-center gap-3">
          <Button variant="ghost" size="icon" onClick={() => navigate(-1)} className="rounded-full bg-card border border-border">
            <ArrowLeft size={18} />
          </Button>
          <h1 className="text-2xl font-black tracking-tight">KOPE</h1>
        </div>

        {/* Hero Card with Money Icon */}
        <div className="rounded-[28px] p-6 bg-gradient-to-br from-primary/15 via-card to-amber-500/15 border border-border shadow-sm flex items-center gap-4">
          <div className="w-12 h-12 rounded-2xl bg-card border border-border flex items-center justify-center text-primary shrink-0 shadow-sm">
            <Banknote size={24} />
          </div>
          <div>
            <h2 className="text-xl font-black tracking-tight">EyeField KOPE</h2>
            <p className="text-sm text-muted-foreground">
              Promote your business or personal brand across EyeField & Cascadea.
            </p>
          </div>
        </div>

        {/* EyeField One Featured Promo Banner */}
        <div
          onClick={() => setShowEyeFieldOne(true)}
          className="rounded-[24px] p-5 bg-amber-50 dark:bg-amber-950/25 border border-amber-300/60 dark:border-amber-700/40 cursor-pointer flex items-center justify-between gap-4 hover:shadow-md transition-shadow"
        >
          <div className="space-y-1">
            <span className="text-[11px] font-black uppercase tracking-wider text-amber-700 dark:text-amber-300">
              EyeField One
            </span>
            <h3 className="text-lg font-black">All-in-One Growth & Monetization</h3>
            <p className="text-xs text-muted-foreground">Priority promos, VIP AI companion, and verified business tools.</p>
          </div>
          <Button className="rounded-full font-bold shrink-0">Explore</Button>
        </div>

        {/* Segmented Company / Individual Tabs */}
        <div className="grid grid-cols-2 p-1 rounded-full bg-secondary border border-border">
          {(["company", "individual"] as const).map((t) => (
            <button
              key={t}
              type="button"
              onClick={() => setTab(t)}
              className={`py-2.5 rounded-full text-sm font-bold transition-all ${
                tab === t ? "bg-primary text-primary-foreground shadow-sm" : "text-muted-foreground hover:text-foreground"
              }`}
            >
              {t === "company" ? "Company" : "Individual"}
            </button>
          ))}
        </div>

        <Card className="rounded-[28px] border-border bg-card shadow-sm">
          <CardContent className="p-6">
            {submitted ? (
              <div className="py-10 text-center space-y-4">
                <div className="w-16 h-16 rounded-full bg-emerald-500/15 text-emerald-600 flex items-center justify-center mx-auto">
                  <CheckCircle2 size={36} />
                </div>
                <h3 className="text-xl font-black">Application Received!</h3>
                <p className="text-sm text-muted-foreground">Our Kope team will reach out within 24 hours.</p>
                <Button variant="outline" onClick={() => setSubmitted(false)} className="rounded-full">
                  Submit Another Request
                </Button>
              </div>
            ) : (
              <form onSubmit={handleApply} className="space-y-4">
                <div className="space-y-1.5">
                  <Label className="font-bold">{tab === "company" ? "Company Name" : "Your Full Name"}</Label>
                  <Input value={name} onChange={(e) => setName(e.target.value)} placeholder="Enter name..." className="h-12 rounded-2xl bg-background" required />
                </div>

                <div className="space-y-1.5">
                  <Label className="font-bold">Email Address</Label>
                  <Input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="you@company.com" className="h-12 rounded-2xl bg-background" required />
                </div>

                {/* Searchable 195 Countries Selector */}
                <div className="space-y-1.5">
                  <Label className="font-bold">Country (195 Countries)</Label>
                  <button
                    type="button"
                    onClick={() => setShowCountryPicker(true)}
                    className="w-full h-12 px-4 rounded-2xl bg-background border border-input text-left text-sm flex items-center justify-between"
                  >
                    <span className={country ? "text-foreground font-medium" : "text-muted-foreground"}>
                      {country || "Select your country..."}
                    </span>
                    <Search size={16} className="text-muted-foreground" />
                  </button>
                </div>

                <div className="space-y-1.5">
                  <Label className="font-bold">Phone Number</Label>
                  <Input value={phone} onChange={(e) => setPhone(e.target.value)} placeholder="+256 ..." className="h-12 rounded-2xl bg-background" />
                </div>

                <div className="space-y-1.5">
                  <Label className="font-bold">Campaign Goal</Label>
                  <select
                    value={goal}
                    onChange={(e) => setGoal(e.target.value)}
                    className="w-full h-12 px-4 rounded-2xl bg-background border border-input text-sm"
                  >
                    {GOALS.map((g) => (
                      <option key={g} value={g}>{g}</option>
                    ))}
                  </select>
                </div>

                {goal === "Custom Goal" && (
                  <Input
                    value={customGoal}
                    onChange={(e) => setCustomGoal(e.target.value)}
                    placeholder="Describe your campaign goal..."
                    className="h-12 rounded-2xl bg-background"
                  />
                )}

                <Button type="submit" disabled={isSubmitting} className="w-full h-12 rounded-full font-bold text-base mt-2">
                  {isSubmitting ? "Submitting..." : "Join Kope Waitlist"}
                </Button>
              </form>
            )}
          </CardContent>
        </Card>
      </div>

      {/* Searchable 195-Country Modal */}
      <Dialog open={showCountryPicker} onOpenChange={setShowCountryPicker}>
        <DialogContent className="rounded-[24px] max-w-md">
          <DialogHeader>
            <DialogTitle className="font-black">Select Country (195)</DialogTitle>
          </DialogHeader>
          <Input
            value={countrySearch}
            onChange={(e) => setCountrySearch(e.target.value)}
            placeholder="Search country or dial code (e.g. Uganda, +256)..."
            className="rounded-xl"
            autoFocus
          />
          <div className="max-h-72 overflow-y-auto space-y-1 mt-2">
            {filteredCountries.map((c) => (
              <button
                key={c}
                type="button"
                onClick={() => {
                  setCountry(c);
                  const dial = c.match(/\(([^)]+)\)/)?.[1];
                  if (dial && (!phone || phone.startsWith("+"))) setPhone(`${dial} `);
                  setShowCountryPicker(false);
                }}
                className={`w-full text-left px-3 py-2.5 rounded-xl text-sm font-medium transition-colors ${
                  country === c ? "bg-primary text-primary-foreground font-bold" : "hover:bg-secondary"
                }`}
              >
                {c}
              </button>
            ))}
          </div>
        </DialogContent>
      </Dialog>

      {/* EyeField One Coming Soon Dialog with Money Icon */}
      <Dialog open={showEyeFieldOne} onOpenChange={setShowEyeFieldOne}>
        <DialogContent className="rounded-[26px] max-w-sm text-center">
          <div className="w-14 h-14 rounded-full bg-primary/12 text-primary flex items-center justify-center mx-auto mb-2">
            <Banknote size={28} />
          </div>
          <DialogHeader>
            <DialogTitle className="text-center font-black">EyeField One — Coming Soon</DialogTitle>
            <DialogDescription className="text-center">
              Unlock priority Cascadea Spotlight placements, verified badges, and Pro Endocard AI tools. Join the Kope waitlist for early access!
            </DialogDescription>
          </DialogHeader>
          <Button onClick={() => setShowEyeFieldOne(false)} className="w-full rounded-full font-bold mt-2">
            Got It
          </Button>
        </DialogContent>
      </Dialog>
    </MainLayout>
  );
};

export default Kope;
