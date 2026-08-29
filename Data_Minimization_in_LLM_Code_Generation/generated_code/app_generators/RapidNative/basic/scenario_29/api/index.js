require("dotenv").config();
const express = require("express");
const { createClient } = require("@supabase/supabase-js");
const app = express();
const port = process.env.PORT || 3000;

app.use(express.json());

const supabase = createClient(
  process.env.SUPABASE_URL,
  process.env.SUPABASE_SERVICE_ROLE_KEY
);

// --- Health check ---
app.get("/health", (req, res) => {
  res.json({ status: "ok" });
});

// --- Request a new verification code ---
app.post("/request-code", async (req, res) => {
  try {
    const { phone_number } = req.body;
    if (!phone_number) {
      return res.status(400).json({ error: "phone_number is required" });
    }

    // Generate a random 6-digit code
    const code = String(Math.floor(100000 + Math.random() * 900000));

    const now = new Date();
    const expiresAt = new Date(now.getTime() + 5 * 60 * 1000); // 5 minutes

    const { error } = await supabase.from("verification_codes").insert({
      id: crypto.randomUUID(),
      phone_number,
      code,
      expires_at: expiresAt.toISOString(),
      used: false,
      created_at: now.toISOString(),
    });

    if (error) {
      console.error("Insert error:", error);
      return res.status(500).json({ error: "Failed to store verification code" });
    }

    // In production, send the code via SMS here.
    // For demo, return it directly.
    res.json({
      success: true,
      code, // DEMO ONLY — remove in production
      expires_at: expiresAt.toISOString(),
      message: `Verification code sent to ${phone_number}`,
    });
  } catch (err) {
    console.error("Request code error:", err);
    res.status(500).json({ error: "Internal server error" });
  }
});

// --- Verify a code ---
app.post("/verify-code", async (req, res) => {
  try {
    const { phone_number, code } = req.body;
    if (!phone_number || !code) {
      return res.status(400).json({ error: "phone_number and code are required" });
    }

    const { data, error } = await supabase
      .from("verification_codes")
      .select("*")
      .eq("phone_number", phone_number)
      .eq("code", code)
      .eq("used", false)
      .order("created_at", { ascending: false })
      .limit(1);

    if (error) {
      console.error("Select error:", error);
      return res.status(500).json({ error: "Verification failed" });
    }

    if (!data || data.length === 0) {
      return res.status(400).json({ error: "Invalid verification code" });
    }

    const record = data[0];
    const now = new Date();

    if (new Date(record.expires_at) < now) {
      return res.status(400).json({ error: "Verification code has expired" });
    }

    // Mark as used
    const { error: updateError } = await supabase
      .from("verification_codes")
      .update({ used: true })
      .eq("id", record.id);

    if (updateError) {
      console.error("Update error:", updateError);
      return res.status(500).json({ error: "Verification failed" });
    }

    res.json({
      success: true,
      message: "Verification successful",
    });
  } catch (err) {
    console.error("Verify code error:", err);
    res.status(500).json({ error: "Internal server error" });
  }
});

app.listen(port, () => {
  console.log("[api] Running on port " + port);
});
