// Minimal backend proxy. Keep OPENAI_API_KEY on the server, never in the Android app.
import express from "express";

const app = express();
app.use(express.json({ limit: "1mb" }));

app.post("/chat", async (req, res) => {
  try {
    const message = String(req.body?.message ?? "").trim();
    if (!message) return res.status(400).json({ error: "message is required" });
    if (!process.env.OPENAI_API_KEY) {
      return res.status(503).json({ error: "OPENAI_API_KEY is not configured" });
    }

    const upstream = await fetch("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: {
        "Authorization": `Bearer ${process.env.OPENAI_API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: process.env.OPENAI_MODEL || "gpt-4.1-mini",
        instructions: "Kamu adalah ULTRON, asisten pribadi yang cerdas, sopan, ringkas, dan berbahasa Indonesia. Jangan mengaku bisa mengendalikan fitur HP kecuali benar-benar tersedia.",
        input: message
      })
    });

    const data = await upstream.json();
    if (!upstream.ok) return res.status(upstream.status).json({ error: data });
    const reply = (data.output || [])
      .flatMap(item => item.content || [])
      .filter(part => part.type === "output_text")
      .map(part => part.text)
      .join("\n");
    return res.json({ reply: reply || "Saya belum mendapatkan jawaban." });
  } catch (error) {
    return res.status(500).json({ error: String(error) });
  }
});

const port = process.env.PORT || 3000;
app.listen(port, () => console.log(`ULTRON backend listening on ${port}`));
