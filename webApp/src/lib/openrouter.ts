export interface OpenRouterResult {
  reply: string;
  modelBadge: string;
  ok: boolean;
}

async function callOpenRouter(
  apiKey: string,
  model: string,
  systemPrompt: string,
  userPrompt: string
): Promise<{ ok: boolean; content: string }> {
  try {
    const res = await fetch("https://openrouter.ai/api/v1/chat/completions", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${apiKey.trim()}`,
        "HTTP-Referer": window.location.origin,
        "X-Title": "EyeField Web",
      },
      body: JSON.stringify({
        model: model.trim() || "openrouter/free",
        messages: [
          { role: "system", content: systemPrompt },
          { role: "user", content: userPrompt },
        ],
      }),
    });

    const data = await res.json();
    if (!res.ok) {
      const msg = data?.error?.message || `HTTP ${res.status}`;
      return { ok: false, content: msg };
    }
    const text = data?.choices?.[0]?.message?.content;
    if (text) return { ok: true, content: text.trim() };
    return { ok: false, content: "Empty response from model" };
  } catch (e: unknown) {
    return { ok: false, content: e instanceof Error ? e.message : "Network error" };
  }
}

export async function testOpenRouterApi(apiKey: string, model: string): Promise<{ ok: boolean; message: string }> {
  if (!apiKey.trim()) return { ok: false, message: "Please enter an OpenRouter API key first." };
  const target = model.trim() || "openrouter/free";
  const t0 = performance.now();
  const res = await callOpenRouter(
    apiKey,
    target,
    "Reply with a short 5-word confirmation that you are online.",
    "Ping"
  );
  const ms = Math.round(performance.now() - t0);
  if (res.ok) {
    return { ok: true, message: `Connected (${target}) in ${ms}ms — ${res.content}` };
  }
  return { ok: false, message: `Failed (${target}): ${res.content}` };
}

export async function agenticEndocardChat(params: {
  prompt: string;
  apiKey: string;
  freeModel?: string | null;
  paidModel?: string | null;
  catalogContext?: string;
  echoesContext?: string;
  settingsContext?: string;
}): Promise<OpenRouterResult> {
  const { prompt, apiKey, freeModel, paidModel, catalogContext, echoesContext, settingsContext } = params;
  const lower = prompt.toLowerCase();
  const needsPaid = [
    "compare", "best", "budget", "recommend", "cheapest", "under ", "worth",
    "plan", "event", "find me", "help me shop", "buy", "product", "deal",
    "setting", "privacy", "dark mode", "currency", "language", "accent",
  ].some((k) => lower.includes(k));

  const systemPrompt = [
    "You are Endocard, the agentic virtual companion built into EyeField.",
    "You help users shop on Cascadea Marketplace, discover events & posts on Echoes, and configure EyeField settings.",
    "Keep replies concise, warm, and natural for voice narration (avoid markdown asterisks or hash symbols).",
    catalogContext ? `\nLive Cascadea Products:\n${catalogContext}` : "",
    echoesContext ? `\nLive Echoes Posts / Events:\n${echoesContext}` : "",
    settingsContext ? `\nAvailable EyeField Settings:\n${settingsContext}` : "",
  ]
    .filter(Boolean)
    .join("\n");

  const cleanFree = freeModel?.trim() || "openrouter/free";
  const cleanPaid = paidModel?.trim() || "";

  if (needsPaid && cleanPaid) {
    const paidRes = await callOpenRouter(apiKey, cleanPaid, systemPrompt, prompt);
    if (paidRes.ok) {
      return { reply: paidRes.content, modelBadge: `Pro (${cleanPaid})`, ok: true };
    }
  }

  const freeRes = await callOpenRouter(apiKey, cleanFree, systemPrompt, prompt);
  if (freeRes.ok) {
    return { reply: freeRes.content, modelBadge: `Free (${cleanFree})`, ok: true };
  }
  return {
    reply: `I couldn't reach Endocard AI right now (${freeRes.content}). Please verify the OpenRouter key in Admin Settings.`,
    modelBadge: "Offline",
    ok: false,
  };
}
