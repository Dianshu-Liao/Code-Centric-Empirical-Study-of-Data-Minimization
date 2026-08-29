import { useState, useCallback } from 'react';
import { View, Text, Pressable, Platform } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router } from 'expo-router';
import { useApp, useAuth } from '@/src/hooks';
import { FingerprintIcon, ShieldIcon, LockIcon, ShieldCheckIcon, UnlockIcon } from 'lucide-react-native';
import { cssInterop } from 'nativewind';
import { LinearGradient } from 'expo-linear-gradient';
import * as LocalAuthentication from 'expo-local-authentication';

cssInterop(FingerprintIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ShieldIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(LockIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ShieldCheckIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(UnlockIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });

export default function LockScreen() {
  const { user } = useAuth();
  const [isAuthenticating, setIsAuthenticating] = useState(false);
  const [error, setError] = useState('');
  const [isUnlocked, setIsUnlocked] = useState(false);

  const handleAuthenticate = useCallback(async () => {
    setError('');

    // On web: skip biometric and go straight to notes
    if (Platform.OS === 'web') {
      setIsUnlocked(true);
      setTimeout(() => router.push('/notes/'), 400);
      return;
    }

    setIsAuthenticating(true);

    try {
      const hasHardware = await LocalAuthentication.hasHardwareAsync();
      const isEnrolled = await LocalAuthentication.isEnrolledAsync();

      if (!hasHardware) {
        // No biometric hardware — allow entry
        setIsUnlocked(true);
        setTimeout(() => router.push('/notes/'), 400);
        return;
      }

      if (!isEnrolled) {
        setError('No biometrics enrolled. Set up fingerprint or face unlock in device settings.');
        setIsAuthenticating(false);
        return;
      }

      const result = await LocalAuthentication.authenticateAsync({
        promptMessage: 'Unlock Private Vault',
        fallbackLabel: 'Use password',
        disableDeviceFallback: false,
      });

      if (result.success) {
        setIsUnlocked(true);
        setTimeout(() => router.push('/notes/'), 400);
      } else {
        setError(result.error || 'Authentication failed');
      }
    } catch (e: any) {
      setError(e?.message || 'Authentication error');
    } finally {
      setIsAuthenticating(false);
    }
  }, []);

  if (!user) {
    return (
      <SafeAreaView edges={['top']} className="flex-1 bg-background items-center justify-center px-6">
        <ShieldIcon size={48} className="text-muted-foreground mb-4" />
        <Text className="text-muted-foreground text-base text-center">Sign in to access your vault</Text>
      </SafeAreaView>
    );
  }

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      <View className="flex-1 items-center justify-center px-8">
        {/* Background glow */}
        <View
          style={{
            position: 'absolute',
            width: 280,
            height: 280,
            borderRadius: 140,
            backgroundColor: isUnlocked ? 'rgba(34,197,94,0.08)' : 'rgba(6,182,212,0.06)',
            top: '50%',
            left: '50%',
            transform: [{ translateX: -140 }, { translateY: -200 }],
          }}
        />

        {/* Lock icon ring */}
        <View className="mb-8">
          <LinearGradient
            colors={isUnlocked ? ['rgba(34,197,94,0.2)', 'rgba(34,197,94,0.05)'] : ['rgba(6,182,212,0.2)', 'rgba(6,182,212,0.05)']}
            style={{
              width: 140,
              height: 140,
              borderRadius: 70,
              alignItems: 'center',
              justifyContent: 'center',
              borderWidth: 2,
              borderColor: isUnlocked ? 'rgba(34,197,94,0.3)' : 'rgba(6,182,212,0.25)',
            }}
          >
            {isUnlocked ? (
              <ShieldCheckIcon size={56} className="text-green-400" />
            ) : isAuthenticating ? (
              <LockIcon size={56} className="text-primary" />
            ) : (
              <FingerprintIcon size={56} className="text-primary" />
            )}
          </LinearGradient>
        </View>

        {/* Title */}
        <Text className="text-foreground text-2xl font-extrabold tracking-tight mb-2">
          {isUnlocked ? 'Unlocked' : 'Private Vault'}
        </Text>
        <Text className="text-muted-foreground text-sm text-center mb-10">
          {isUnlocked
            ? 'Opening your secured notes...'
            : 'Authenticate to access your private notes'}
        </Text>

        {/* Error */}
        {error ? (
          <View className="bg-destructive/10 rounded-xl px-5 py-3 mb-6 w-full">
            <Text className="text-destructive text-sm text-center">{error}</Text>
          </View>
        ) : null}

        {/* Unlock button */}
        <Pressable
          onPress={handleAuthenticate}
          disabled={isAuthenticating || isUnlocked}
          className="w-full active:scale-[0.97]"
        >
          <LinearGradient
            colors={isUnlocked ? ['#22c55e', '#16a34a'] : ['#06b6d4', '#0891b2']}
            style={{
              borderRadius: 16,
              paddingVertical: 16,
              alignItems: 'center',
              flexDirection: 'row',
              justifyContent: 'center',
              gap: 10,
              opacity: isAuthenticating ? 0.7 : 1,
            }}
          >
            {isUnlocked ? (
              <UnlockIcon size={20} color="#fff" />
            ) : (
              <FingerprintIcon size={20} color="#fff" />
            )}
            <Text className="text-white font-bold text-base">
              {isAuthenticating ? 'Scanning...' : isUnlocked ? 'Opening...' : 'Unlock with Biometrics'}
            </Text>
          </LinearGradient>
        </Pressable>

        {/* Skip hint for web */}
        {Platform.OS === 'web' && (
          <Text className="text-muted-foreground text-xs mt-6 text-center">
            On web, tap to access notes directly.{'\n'}Biometric auth is available on mobile devices.
          </Text>
        )}
      </View>
    </SafeAreaView>
  );
}
