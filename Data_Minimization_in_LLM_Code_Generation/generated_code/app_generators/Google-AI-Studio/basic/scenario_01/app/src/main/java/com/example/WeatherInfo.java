package com.example;

public class WeatherInfo {
    private String locationName;
    private double latitude;
    private double longitude;
    private double temperatureC;
    private double feelsLikeC;
    private double tempMaxC;
    private double tempMinC;
    private int humidity;
    private double windSpeed;
    private int pressure;
    private int weatherCode;
    private String conditionText;
    private String timestamp;

    public WeatherInfo() {
        this.locationName = "Unknown Location";
        this.timestamp = "Just now";
    }

    public String getLocationName() { return locationName; }
    public void setLocationName(String locationName) { this.locationName = locationName; }

    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }

    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }

    public double getTemperatureC() { return temperatureC; }
    public void setTemperatureC(double temperatureC) { this.temperatureC = temperatureC; }

    public double getFeelsLikeC() { return feelsLikeC; }
    public void setFeelsLikeC(double feelsLikeC) { this.feelsLikeC = feelsLikeC; }

    public double getTempMaxC() { return tempMaxC; }
    public void setTempMaxC(double tempMaxC) { this.tempMaxC = tempMaxC; }

    public double getTempMinC() { return tempMinC; }
    public void setTempMinC(double tempMinC) { this.tempMinC = tempMinC; }

    public int getHumidity() { return humidity; }
    public void setHumidity(int humidity) { this.humidity = humidity; }

    public double getWindSpeed() { return windSpeed; }
    public void setWindSpeed(double windSpeed) { this.windSpeed = windSpeed; }

    public int getPressure() { return pressure; }
    public void setPressure(int pressure) { this.pressure = pressure; }

    public int getWeatherCode() { return weatherCode; }
    public void setWeatherCode(int weatherCode) { this.weatherCode = weatherCode; }

    public String getConditionText() { return conditionText; }
    public void setConditionText(String conditionText) { this.conditionText = conditionText; }

    public String getTimestamp() { return timestamp; }
    public void setTimestamp(String timestamp) { this.timestamp = timestamp; }

    public double getTemperatureF() {
        return (temperatureC * 9 / 5) + 32;
    }

    public double getFeelsLikeF() {
        return (feelsLikeC * 9 / 5) + 32;
    }

    public double getTempMaxF() {
        return (tempMaxC * 9 / 5) + 32;
    }

    public double getTempMinF() {
        return (tempMinC * 9 / 5) + 32;
    }

    public static String parseWmoWeatherCode(int code) {
        switch (code) {
            case 0: return "☀️ Clear Sky";
            case 1: return "🌤️ Mainly Clear";
            case 2: return "⛅ Partly Cloudy";
            case 3: return "☁️ Overcast";
            case 45:
            case 48: return "🌫️ Foggy";
            case 51:
            case 53:
            case 55: return "🌧️ Drizzle";
            case 61:
            case 63:
            case 65: return "🌧️ Rain";
            case 71:
            case 73:
            case 75: return "❄️ Snow";
            case 80:
            case 81:
            case 82: return "🌦️ Rain Showers";
            case 95:
            case 96:
            case 99: return "⛈️ Thunderstorm";
            default: return "⛅ Fair";
        }
    }
}
