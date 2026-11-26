"use client";

import React, { useState } from "react";
import { useNavigate } from "react-router-dom";
import { Smartphone, Mail, Phone, CheckCircle2, MessageCircle, ArrowLeft, Sparkles } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogDescription } from "@/components/ui/dialog";
import { supabase } from "@/integrations/supabase/client";
import { toast } from "sonner";
import logo from "@/assets/logo.png";

const ADMIN_WHATSAPP_NUMBER = "256793278922"; // +256793278922

const JoinEyeFieldTester = () => {
  const navigate = useNavigate();
  const [platform, setPlatform] = useState<"android" | "ios">("android");
  const [email, setEmail] = useState("");
  const [whatsappNumber, setWhatsappNumber] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [showConfirmPopup, setShowConfirmPopup] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const cleanEmail = email.trim();
    const cleanPhone = whatsappNumber.trim();
    if (!cleanEmail || !cleanEmail.includes("@")) {
      toast.error("Please enter a valid email address.");
      return;
    }
    if (!cleanPhone || cleanPhone.length < 6) {
      toast.error("Please enter a valid WhatsApp number.");
      return;
    }

    setIsSubmitting(true);
    try {
      // Best-effort save to Supabase tester_signups table (never blocks confirmation popup)
      await supabase.from("tester_signups").insert({
        platform,
        email: cleanEmail,
        whatsapp_number: cleanPhone,
      });
    } catch {
      // Ignore if table not created yet
    } finally {
      setIsSubmitting(false);
      setShowConfirmPopup(true);
    }
  };

  const buildWhatsAppUrl = () => {
    const platformLabel = platform === "android" ? "Android (Play Store)" : "iOS (App Store / TestFlight)";
    const frenchMessage = `Bonjour, veuillez s'il vous plaît ajouter mon compte à la liste des testeurs EyeField (${platformLabel}). Voici mon adresse e-mail : ${email.trim()}. Mon numéro WhatsApp : ${whatsappNumber.trim()}. Merci !`;
    return `https://wa.me/${ADMIN_WHATSAPP_NUMBER}?text=${encodeURIComponent(frenchMessage)}`;
  };

  return (
    <div className="min-h-screen bg-[#0D1B2A] text-foreground flex flex-col items-center justify-center p-5 relative overflow-hidden">
      {/* Full-bleed Pexels Background Video */}
      <video
        autoPlay
        loop
        muted
        playsInline
        className="fixed inset-0 w-full h-full object-cover z-0 pointer-events-none"
      >
        <source src="https://videos.pexels.com/video-files/6279142/6279142-hd_1920_1080_30fps.mp4" type="video/mp4" />
        <source src="https://videos.pexels.com/video-files/6279142/6279142-uhd_3840_2160_30fps.mp4" type="video/mp4" />
      </video>
      {/* Subtle Navy-Tinted Scrim for Crisp Readability */}
      <div className="fixed inset-0 bg-[#0D1B2A]/60 backdrop-blur-[2px] z-0 pointer-events-none" />

      <div className="w-full max-w-md space-y-6 relative z-10">
        {/* Top bar */}
        <div className="flex items-center justify-between">
          <Button
            variant="ghost"
            size="sm"
            onClick={() => navigate("/")}
            className="rounded-full gap-2 text-white/90 hover:text-white hover:bg-white/15"
          >
            <ArrowLeft size={16} /> EyeField Home
          </Button>
          <span className="inline-flex items-center px-3.5 py-1 rounded-full bg-[#1D3557] text-white text-[11px] font-black uppercase tracking-wider shadow-sm">
            Beta Program
          </span>
        </div>

        {/* Main Card */}
        <div className="bg-card/92 backdrop-blur-xl border border-white/20 dark:border-white/10 rounded-[28px] p-7 shadow-2xl space-y-6">
          <div className="text-center space-y-3">
            <div className="w-16 h-16 rounded-2xl bg-[#1D3557]/12 flex items-center justify-center mx-auto overflow-hidden p-2">
              <img src={logo} alt="EyeField" className="w-full h-full object-contain" />
            </div>
            <h1 className="text-2xl sm:text-3xl font-black tracking-tight">
              Join the Tester Campaign
            </h1>
            <p className="text-sm text-muted-foreground leading-relaxed">
              Get early access to the new EyeField mobile app on Android or iOS and help us shape the future of EyeField.
            </p>
          </div>

          <form onSubmit={handleSubmit} className="space-y-5">
            {/* Platform Selector */}
            <div className="space-y-2">
              <Label className="font-bold text-xs uppercase tracking-wider text-muted-foreground">
                Choose Your Platform
              </Label>
              <div className="grid grid-cols-2 gap-3">
                <button
                  type="button"
                  onClick={() => setPlatform("android")}
                  className={`flex flex-col items-center justify-center gap-2 p-4 rounded-2xl border transition-all ${
                    platform === "android"
                      ? "bg-[#1D3557] text-white border-[#1D3557] shadow-md"
                      : "bg-background/80 text-foreground border-border hover:bg-secondary"
                  }`}
                >
                  <Smartphone size={22} />
                  <span className="font-black text-sm">Android</span>
                  <span className={`text-[10px] font-semibold ${platform === "android" ? "text-white/80" : "text-muted-foreground"}`}>
                    Google Play Store
                  </span>
                </button>

                <button
                  type="button"
                  onClick={() => setPlatform("ios")}
                  className={`flex flex-col items-center justify-center gap-2 p-4 rounded-2xl border transition-all ${
                    platform === "ios"
                      ? "bg-[#1D3557] text-white border-[#1D3557] shadow-md"
                      : "bg-background/80 text-foreground border-border hover:bg-secondary"
                  }`}
                >
                  <Smartphone size={22} />
                  <span className="font-black text-sm">iOS</span>
                  <span className={`text-[10px] font-semibold ${platform === "ios" ? "text-white/80" : "text-muted-foreground"}`}>
                    Apple App Store
                  </span>
                </button>
              </div>
            </div>

            {/* Email Address */}
            <div className="space-y-1.5">
              <Label htmlFor="tester-email" className="font-bold text-sm">
                {platform === "android" ? "Google Play Email Address" : "Apple ID Email Address"}
              </Label>
              <div className="relative">
                <Mail size={16} className="absolute left-4 top-1/2 -translate-y-1/2 text-muted-foreground" />
                <Input
                  id="tester-email"
                  type="email"
                  value={email}
                  onChange={(e) => setEmail(e.target.value)}
                  placeholder="you@example.com"
                  className="pl-11 h-12 rounded-2xl bg-background/90"
                  required
                />
              </div>
            </div>

            {/* WhatsApp Number */}
            <div className="space-y-1.5">
              <Label htmlFor="tester-whatsapp" className="font-bold text-sm">
                WhatsApp Number
              </Label>
              <div className="relative">
                <Phone size={16} className="absolute left-4 top-1/2 -translate-y-1/2 text-muted-foreground" />
                <Input
                  id="tester-whatsapp"
                  type="tel"
                  value={whatsappNumber}
                  onChange={(e) => setWhatsappNumber(e.target.value)}
                  placeholder="+256 7XX XXX XXX"
                  className="pl-11 h-12 rounded-2xl bg-background/90"
                  required
                />
              </div>
            </div>

            <Button
              type="submit"
              disabled={isSubmitting}
              className="w-full h-12 rounded-full font-black text-base bg-[#1D3557] hover:bg-[#152843] text-white shadow-lg"
            >
              {isSubmitting ? "Submitting..." : "Join the Tester Campaign"}
            </Button>
          </form>
        </div>

        <p className="text-center text-[11px] text-white/75">
          © 2026 EyeField Beta Testing Program
        </p>
      </div>

      {/* Confirmation Popup with French WhatsApp Button */}
      <Dialog open={showConfirmPopup} onOpenChange={setShowConfirmPopup}>
        <DialogContent className="rounded-[26px] max-w-sm text-center p-6">
          <div className="w-16 h-16 rounded-full bg-emerald-500/15 text-emerald-600 flex items-center justify-center mx-auto mb-1">
            <CheckCircle2 size={36} />
          </div>
          <DialogHeader>
            <DialogTitle className="text-center text-xl font-black">
              You're Almost In!
            </DialogTitle>
            <DialogDescription className="text-center text-sm leading-relaxed pt-1">
              {platform === "android"
                ? "Thank you for joining the EyeField Android Tester Campaign! Please wait while our team adds your email—we will send you the Google Play Store testing link shortly."
                : "Thank you for joining the EyeField iOS Tester Campaign! Please wait while our team adds your Apple ID—we will send you the App Store / TestFlight testing link shortly."}
            </DialogDescription>
          </DialogHeader>

          <div className="bg-secondary/60 rounded-2xl p-3 text-xs text-left space-y-1 my-2">
            <p><span className="font-bold">Platform:</span> {platform === "android" ? "Android (Play Store)" : "iOS (App Store)"}</p>
            <p className="truncate"><span className="font-bold">Email:</span> {email.trim()}</p>
            <p><span className="font-bold">WhatsApp:</span> {whatsappNumber.trim()}</p>
          </div>

          <div className="space-y-2.5 pt-1">
            <a
              href={buildWhatsAppUrl()}
              target="_blank"
              rel="noreferrer"
              className="w-full h-12 rounded-full bg-[#25D366] hover:bg-[#1ebe5d] text-white font-black text-sm inline-flex items-center justify-center gap-2 shadow-sm transition-colors"
            >
              <MessageCircle size={18} />
              Text Admin on WhatsApp
            </a>
            <Button
              variant="ghost"
              onClick={() => setShowConfirmPopup(false)}
              className="w-full rounded-full text-xs font-bold text-muted-foreground"
            >
              Close
            </Button>
          </div>
        </DialogContent>
      </Dialog>
    </div>
  );
};

export default JoinEyeFieldTester;
