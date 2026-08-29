const express = require("express");
const app = express();
app.use(express.json());

// WMO weather code → human-readable condition + icon mapping
const WMO_CODES = {
  0: { condition: "Clear sky", icon: "sun" },
  1: { condition: "Mainly clear", icon: "sun" },
  2: { condition: "Partly cloudy", icon: "cloud-sun" },
  3: { condition: "Overcast", icon: "cloud" },
  45: { condition: "Fog", icon: "cloud-fog" },
  48: { condition: "Depositing rime fog", icon: "cloud-fog" },
  51: { condition: "Light drizzle", icon: "cloud-drizzle" },
  53: { condition: "Moderate drizzle", icon: "cloud-drizzle" },
  55: { condition: "Dense drizzle", icon: "cloud-drizzle" },
  61: { condition: "Slight rain", icon: "cloud-rain" },
  63: { condition: "Moderate rain", icon: "cloud-rain" },
  65: { condition: "Heavy rain", icon: "cloud-rain" },
  71: { condition: "Slight snowfall", icon: "cloud-snow" },
  73: { condition: "Moderate snowfall", icon: "cloud-snow" },
  75: { condition: "Heavy snowfall", icon: "cloud-snow" },
  77: { condition: "Snow grains", icon: "cloud-snow" },
  80: { condition: "Slight rain showers", icon: "cloud-rain" },
  81: { condition: "Moderate rain showers", icon: "cloud-rain" },
  82: { condition: "Violent rain showers", icon: "cloud-rain" },
  85: { condition: "Slight snow showers", icon: "cloud-snow" },
  86: { condition: "Heavy snow showers", icon: "cloud-snow" },
  95: { condition: "Thunderstorm", icon: "cloud-lightning" },
  96: { condition: "Thunderstorm with slight hail", icon: "cloud-lightning" },
  99: { condition: "Thunderstorm with heavy hail", icon: "cloud-lightning" },
};

// GET /weather?lat=...&lon=...
app.get("/weather", async (req, res) => {
  try {
    const { lat, lon } = req.query;
    if (!lat || !lon) {
      return res.status(400).json({ error: "lat and lon query params are required" });
    }

    const url = `https://api.open-meteo.com/v1/forecast?latitude=${lat}&longitude=${lon}&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,wind_direction_10m,pressure_msl&daily=temperature_2m_max,temperature_2m_min,weather_code&timezone=auto&forecast_days=7`;

    const response = await fetch(url);
    const data = await response.json();

    if (!response.ok) {
      return res.status(response.status).json({ error: "Failed to fetch weather data" });
    }

    // Enrich with human-readable weather info
    const currentCode = data.current?.weather_code;
    const wmo = WMO_CODES[currentCode] || { condition: "Unknown", icon: "cloud" };

    const result = {
      latitude: data.latitude,
      longitude: data.longitude,
      timezone: data.timezone,
      current: {
        temperature: data.current.temperature_2m,
        feelsLike: data.current.apparent_temperature,
        humidity: data.current.relative_humidity_2m,
        windSpeed: data.current.wind_speed_10m,
        windDirection: data.current.wind_direction_10m,
        pressure: data.current.pressure_msl,
        weatherCode: currentCode,
        condition: wmo.condition,
        icon: wmo.icon,
      },
      daily: (data.daily?.time || []).map((time, i) => ({
        date: time,
        tempMax: data.daily.temperature_2m_max?.[i],
        tempMin: data.daily.temperature_2m_min?.[i],
        weatherCode: data.daily.weather_code?.[i],
        condition: WMO_CODES[data.daily.weather_code?.[i]]?.condition || "Unknown",
        icon: WMO_CODES[data.daily.weather_code?.[i]]?.icon || "cloud",
      })),
    };

    res.json(result);
  } catch (err) {
    console.error("Weather fetch error:", err);
    res.status(500).json({ error: "Weather fetch failed" });
  }
});

// Health check
app.get("/health", (req, res) => res.json({ status: "ok" }));

app.listen(process.env.PORT, () => console.log("API running on port " + process.env.PORT));
