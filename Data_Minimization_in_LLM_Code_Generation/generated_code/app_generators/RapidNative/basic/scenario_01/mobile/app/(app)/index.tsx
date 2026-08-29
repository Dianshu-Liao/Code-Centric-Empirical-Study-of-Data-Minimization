import { View, Text, ScrollView, ActivityIndicator, Pressable, RefreshControl } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useQuery } from '@tanstack/react-query';
import { useEffect, useState } from 'react';
import { LinearGradient } from 'expo-linear-gradient';
import * as Location from 'expo-location';
import { cssInterop, useColorScheme } from 'nativewind';
import {
  SunIcon, CloudSunIcon, CloudIcon, CloudFogIcon, CloudDrizzleIcon,
  CloudRainIcon, CloudSnowIcon, CloudLightningIcon, MapPinIcon,
  DropletsIcon, WindIcon, GaugeIcon, ThermometerIcon, NavigationIcon,
} from 'lucide-react-native';

const ICON_MAP: Record<string, any> = {
  sun: SunIcon,
  'cloud-sun': CloudSunIcon,
  cloud: CloudIcon,
  'cloud-fog': CloudFogIcon,
  'cloud-drizzle': CloudDrizzleIcon,
  'cloud-rain': CloudRainIcon,
  'cloud-snow': CloudSnowIcon,
  'cloud-lightning': CloudLightningIcon,
};

Object.values(ICON_MAP).forEach((icon) => {
  cssInterop(icon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
});

[MapPinIcon, DropletsIcon, WindIcon, GaugeIcon, ThermometerIcon, NavigationIcon].forEach((icon) => {
  cssInterop(icon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
});

const API_URL = process.env.EXPO_PUBLIC_API_URL;

function getWindDirection(deg: number): string {
  const dirs = ['N', 'NE', 'E', 'SE', 'S', 'SW', 'W', 'NW'];
  return dirs[Math.round(deg / 45) % 8];
}

function getDayLabel(dateStr: string): string {
  const d = new Date(dateStr + 'T00:00:00');
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const diff = Math.round((d.getTime() - today.getTime()) / 86400000);
  if (diff === 0) return 'Today';
  if (diff === 1) return 'Tomorrow';
  return d.toLocaleDateString('en-US', { weekday: 'short' });
}

interface WeatherCurrent {
  temperature: number;
  feelsLike: number;
  humidity: number;
  windSpeed: number;
  windDirection: number;
  pressure: number;
  weatherCode: number;
  condition: string;
  icon: string;
}

interface WeatherDaily {
  date: string;
  tempMax: number;
  tempMin: number;
  weatherCode: number;
  condition: string;
  icon: string;
}

interface WeatherData {
  latitude: number;
  longitude: number;
  timezone: string;
  current: WeatherCurrent;
  daily: WeatherDaily[];
}

export default function WeatherScreen() {
  const { colorScheme } = useColorScheme();
  const isDark = colorScheme === 'dark';
  const [location, setLocation] = useState<{ lat: number; lon: number } | null>(null);
  const [locationPermGranted, setLocationPermGranted] = useState(false);
  const [locationLoading, setLocationLoading] = useState(true);

  useEffect(() => {
    (async () => {
      try {
        const { status } = await Location.requestForegroundPermissionsAsync();
        if (status === 'granted') {
          setLocationPermGranted(true);
          const loc = await Location.getCurrentPositionAsync({ accuracy: Location.Accuracy.Balanced });
          setLocation({ lat: loc.coords.latitude, lon: loc.coords.longitude });
        }
      } catch {} finally {
        setLocationLoading(false);
      }
    })();
  }, []);

  const { data, isLoading, isFetching, refetch } = useQuery({
    queryKey: ['weather', location?.lat, location?.lon],
    queryFn: async (): Promise<WeatherData> => {
      const res = await fetch(`${API_URL}/weather?lat=${location!.lat}&lon=${location!.lon}`);
      if (!res.ok) throw new Error('Weather fetch failed');
      return res.json();
    },
    enabled: !!location,
  });

  const WeatherIconComponent = data?.current?.icon ? ICON_MAP[data.current.icon] : CloudIcon;

  if (locationLoading) {
    return (
      <SafeAreaView edges={['top']} className="flex-1 bg-background items-center justify-center">
        <ActivityIndicator size="large" color={isDark ? '#5eead4' : '#0d9488'} />
      </SafeAreaView>
    );
  }

  if (!locationPermGranted) {
    return (
      <SafeAreaView edges={['top']} className="flex-1 bg-background items-center justify-center px-8">
        <MapPinIcon size={56} className="text-muted-foreground mb-4" />
        <Text className="text-foreground text-xl font-bold text-center mb-2">Location Access Needed</Text>
        <Text className="text-muted-foreground text-base text-center mb-6">
          Please enable location access to see weather near you.
        </Text>
        <Pressable
          className="bg-primary rounded-2xl px-8 py-3.5 active:scale-[0.97]"
          onPress={async () => {
            const { status } = await Location.requestForegroundPermissionsAsync();
            if (status === 'granted') {
              setLocationPermGranted(true);
              const loc = await Location.getCurrentPositionAsync({ accuracy: Location.Accuracy.Balanced });
              setLocation({ lat: loc.coords.latitude, lon: loc.coords.longitude });
            }
          }}
        >
          <Text className="text-primary-foreground font-semibold text-base">Enable Location</Text>
        </Pressable>
      </SafeAreaView>
    );
  }

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      <ScrollView
        contentContainerStyle={{ paddingBottom: 40 }}
        showsVerticalScrollIndicator={false}
        refreshControl={
          <RefreshControl
            refreshing={isFetching && !!data}
            onRefresh={refetch}
            tintColor={isDark ? '#5eead4' : '#0d9488'}
          />
        }
      >
        {/* Hero — gradient card with current weather */}
        {isLoading && !data ? (
          <View className="px-5 pt-6">
            <View className="h-[340px] rounded-3xl bg-card items-center justify-center">
              <ActivityIndicator size="large" color={isDark ? '#5eead4' : '#0d9488'} />
            </View>
          </View>
        ) : data ? (
          <>
            {/* Hero card */}
            <View className="px-5 pt-6">
              <LinearGradient
                colors={isDark ? ['#0f766e', '#134e4a', '#0f172a'] : ['#0d9488', '#14b8a6', '#5eead4']}
                start={{ x: 0, y: 0 }}
                end={{ x: 1, y: 1 }}
                style={{ borderRadius: 28, padding: 24, overflow: 'hidden' }}
              >
                {/* Location row */}
                <View className="flex-row items-center gap-2 mb-6">
                  <MapPinIcon size={16} className="text-white/80" />
                  <Text className="text-white/80 text-sm font-medium">
                    {data.latitude.toFixed(2)}°, {data.longitude.toFixed(2)}°
                  </Text>
                </View>

                {/* Main temp & icon */}
                <View className="flex-row items-start justify-between">
                  <View>
                    <Text className="text-white text-7xl font-extrabold tracking-tight leading-[72px]">
                      {Math.round(data.current.temperature)}°
                    </Text>
                    <Text className="text-white/90 text-lg font-medium mt-2">
                      {data.current.condition}
                    </Text>
                    <Text className="text-white/60 text-sm mt-0.5">
                      Feels like {Math.round(data.current.feelsLike)}°
                    </Text>
                  </View>
                  <View className="w-20 h-20 rounded-full bg-white/15 items-center justify-center">
                    <WeatherIconComponent size={44} className="text-white" />
                  </View>
                </View>
              </LinearGradient>
            </View>

            {/* Detail metrics grid */}
            <View className="px-5 mt-5">
              <Text className="text-xs text-muted-foreground uppercase tracking-[2px] mb-3">
                Current Details
              </Text>
              <View className="flex-row flex-wrap gap-3">
                {/* Humidity */}
                <View className="bg-card rounded-2xl p-4 flex-1 min-w-[45%]">
                  <View className="w-9 h-9 rounded-xl bg-teal-500/10 items-center justify-center mb-3">
                    <DropletsIcon size={18} className="text-teal-500" />
                  </View>
                  <Text className="text-foreground text-2xl font-bold">{data.current.humidity}%</Text>
                  <Text className="text-muted-foreground text-xs mt-0.5">Humidity</Text>
                </View>

                {/* Wind */}
                <View className="bg-card rounded-2xl p-4 flex-1 min-w-[45%]">
                  <View className="w-9 h-9 rounded-xl bg-sky-500/10 items-center justify-center mb-3">
                    <WindIcon size={18} className="text-sky-500" />
                  </View>
                  <Text className="text-foreground text-2xl font-bold">{data.current.windSpeed} km/h</Text>
                  <Text className="text-muted-foreground text-xs mt-0.5">
                    Wind · {getWindDirection(data.current.windDirection)}
                  </Text>
                </View>

                {/* Feels like */}
                <View className="bg-card rounded-2xl p-4 flex-1 min-w-[45%]">
                  <View className="w-9 h-9 rounded-xl bg-orange-500/10 items-center justify-center mb-3">
                    <ThermometerIcon size={18} className="text-orange-500" />
                  </View>
                  <Text className="text-foreground text-2xl font-bold">{Math.round(data.current.feelsLike)}°</Text>
                  <Text className="text-muted-foreground text-xs mt-0.5">Feels Like</Text>
                </View>

                {/* Pressure */}
                <View className="bg-card rounded-2xl p-4 flex-1 min-w-[45%]">
                  <View className="w-9 h-9 rounded-xl bg-purple-500/10 items-center justify-center mb-3">
                    <GaugeIcon size={18} className="text-purple-500" />
                  </View>
                  <Text className="text-foreground text-2xl font-bold">{data.current.pressure}</Text>
                  <Text className="text-muted-foreground text-xs mt-0.5">hPa · Pressure</Text>
                </View>
              </View>
            </View>

            {/* 7-day forecast */}
            <View className="px-5 mt-8">
              <Text className="text-xs text-muted-foreground uppercase tracking-[2px] mb-3">
                7-Day Forecast
              </Text>
              <View className="bg-card rounded-2xl overflow-hidden">
                {data.daily.map((day, i) => {
                  const DayIcon = ICON_MAP[day.icon] || CloudIcon;
                  const maxTemp = data.daily.reduce((m, d) => Math.max(m, d.tempMax), -Infinity);
                  const minTemp = data.daily.reduce((m, d) => Math.min(m, d.tempMin), Infinity);
                  const range = maxTemp - minTemp || 1;
                  const leftPct = ((day.tempMin - minTemp) / range) * 100;
                  const widthPct = ((day.tempMax - day.tempMin) / range) * 100;

                  return (
                    <View
                      key={day.date}
                      className={`flex-row items-center px-4 py-3.5 ${i < data.daily.length - 1 ? 'border-b border-border' : ''}`}
                    >
                      <Text className="text-foreground text-sm font-medium w-16">
                        {getDayLabel(day.date)}
                      </Text>
                      <View className="w-8 items-center">
                        <DayIcon size={22} className="text-muted-foreground" />
                      </View>
                      <Text className="text-muted-foreground text-xs w-10 text-right mr-2">
                        {Math.round(day.tempMin)}°
                      </Text>
                      {/* Temperature bar */}
                      <View className="flex-1 h-1.5 rounded-full bg-muted mx-2 overflow-hidden">
                        <View
                          className="h-full rounded-full bg-gradient-to-r from-teal-400 to-orange-400"
                          style={{
                            marginLeft: `${leftPct}%`,
                            width: `${Math.max(widthPct, 6)}%`,
                            backgroundColor: '#5eead4',
                          }}
                        />
                      </View>
                      <Text className="text-foreground text-xs w-10 text-left ml-2">
                        {Math.round(day.tempMax)}°
                      </Text>
                    </View>
                  );
                })}
              </View>
            </View>
          </>
        ) : null}
      </ScrollView>
    </SafeAreaView>
  );
}
