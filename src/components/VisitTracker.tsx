import { useEffect, useRef } from "react";
import { supabase } from "@/integrations/supabase/client";
import { useUser } from "@/context/UserContext";

/**
 * Qualified App Visit Tracker (>= 1 continuous minute in the app).
 * Only records a visit in Supabase `app_visits` after 60 seconds of active session.
 */
export const VisitTracker = () => {
  const { user } = useUser();
  const recordedRef = useRef(false);

  useEffect(() => {
    if (recordedRef.current) return;
    const timer = window.setTimeout(async () => {
      if (recordedRef.current) return;
      recordedRef.current = true;
      const uid = user?.id || null;
      const visitKey = `eyefield_has_visited_${uid || "guest"}`;
      const isReturning = localStorage.getItem(visitKey) === "true";
      localStorage.setItem(visitKey, "true");
      try {
        await supabase.from("app_visits").insert({
          user_id: uid,
          is_returning: isReturning,
          duration_seconds: 60,
        });
      } catch {
        // Ignore if table not yet created
      }
    }, 60_000);

    return () => window.clearTimeout(timer);
  }, [user?.id]);

  return null;
};
