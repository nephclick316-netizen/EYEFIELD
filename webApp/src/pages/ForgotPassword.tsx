import React, { useState } from "react";
import { useNavigate, useSearchParams } from "react-router-dom";
import { ArrowLeft, Lock, Mail, CheckCircle2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { supabase } from "@/lib/supabase";

const ForgotPassword = () => {
  const navigate = useNavigate();
  const [params] = useSearchParams();
  const [email, setEmail] = useState(params.get("email") || "");
  const [isSending, setIsSending] = useState(false);
  const [isSent, setIsSent] = useState(false);
  const [errorMsg, setErrorMsg] = useState<string | null>(null);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = email.trim();
    if (!trimmed || !trimmed.includes("@")) {
      setErrorMsg("Please enter a valid email address.");
      return;
    }
    setIsSending(true);
    setErrorMsg(null);
    try {
      const { error } = await supabase.auth.resetPasswordForEmail(trimmed, {
        redirectTo: `${window.location.origin}/login`,
      });
      if (error) throw error;
      setIsSent(true);
    } catch {
      setErrorMsg("Could not send reset email right now. Please check your email and try again.");
    } finally {
      setIsSending(false);
    }
  };

  return (
    <div className="min-h-screen bg-background flex items-center justify-center p-6">
      <div className="w-full max-w-md bg-card border border-border rounded-[28px] p-8 shadow-sm space-y-6">
        <button
          onClick={() => navigate("/login")}
          className="inline-flex items-center gap-2 text-sm font-semibold text-muted-foreground hover:text-foreground transition-colors"
        >
          <ArrowLeft size={16} /> Back to Sign In
        </button>

        <div className="flex flex-col items-center text-center space-y-3">
          <div className="w-16 h-16 rounded-full bg-primary/10 text-primary flex items-center justify-center">
            {isSent ? <CheckCircle2 size={32} /> : <Lock size={28} />}
          </div>
          <h1 className="text-2xl font-black tracking-tight">
            {isSent ? "Check Your Email" : "Forgot Your Password?"}
          </h1>
          <p className="text-sm text-muted-foreground">
            {isSent
              ? `We sent a password reset link to ${email}. Please check your inbox and spam folder.`
              : "Enter the email address linked to your EyeField account and we will send you a secure reset link."}
          </p>
        </div>

        {!isSent ? (
          <form onSubmit={handleSubmit} className="space-y-4">
            <div className="relative">
              <Mail size={16} className="absolute left-4 top-1/2 -translate-y-1/2 text-muted-foreground" />
              <Input
                type="email"
                value={email}
                onChange={(e) => {
                  setEmail(e.target.value);
                  setErrorMsg(null);
                }}
                placeholder="you@example.com"
                className="pl-11 h-12 rounded-2xl bg-background"
                required
              />
            </div>
            {errorMsg && <p className="text-xs font-semibold text-destructive text-center">{errorMsg}</p>}
            <Button type="submit" disabled={isSending} className="w-full h-12 rounded-full font-bold">
              {isSending ? "Sending..." : "Send Reset Link"}
            </Button>
          </form>
        ) : (
          <Button onClick={() => navigate("/login")} className="w-full h-12 rounded-full font-bold">
            Return to Sign In
          </Button>
        )}
      </div>
    </div>
  );
};

export default ForgotPassword;
