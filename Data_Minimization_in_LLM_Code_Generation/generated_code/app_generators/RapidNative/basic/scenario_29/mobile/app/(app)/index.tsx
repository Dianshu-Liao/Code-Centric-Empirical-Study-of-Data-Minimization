import { useState } from 'react';
import { View, Text, TextInput, Pressable, ActivityIndicator, ScrollView } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useRouter } from 'expo-router';
import { ShieldCheckIcon, PhoneIcon, ClockIcon } from 'lucide-react-native';
import { cssInterop } from 'nativewind';
import { useApp } from '@/src/hooks';

cssInterop(ShieldCheckIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(PhoneIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ClockIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });

export default function RequestCodeScreen() {
  const { client } = useApp();
  const router = useRouter();
  const [phoneNumber, setPhoneNumber] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [generatedCode, setGeneratedCode] = useState('');

  const formatPhone = (text: string) => {
    const digits = text.replace(/\D/g, '');
    if (digits.length <= 3) return digits;
    if (digits.length <= 6) return `(${digits.slice(0, 3)}) ${digits.slice(3)}`;
    return `(${digits.slice(0, 3)}) ${digits.slice(3, 6)}-${digits.slice(6, 10)}`;
  };

  const handleRequestCode = async () => {
    setError('');
    setGeneratedCode('');
    const digits = phoneNumber.replace(/\D/g, '');
    if (digits.length < 10) {
      setError('Please enter a valid 10-digit phone number');
      return;
    }
    setLoading(true);
    try {
      const code = String(Math.floor(100000 + Math.random() * 900000));
      const expiresAt = new Date(Date.now() + 5 * 60 * 1000).toISOString();
      const { error: insertError } = await client.from('verification_codes').insert({
        id: crypto.randomUUID(),
        phone_number: `+1${digits}`,
        code,
        expires_at: expiresAt,
        used: false,
        created_at: new Date().toISOString(),
      });
      if (insertError) throw insertError;
      setGeneratedCode(code);
      setTimeout(() => {
        router.push(`/verify?phone=+1${digits}&code=${code}`);
      }, 1500);
    } catch (e: any) {
      setError(e.message || 'Failed to send code');
    } finally {
      setLoading(false);
    }
  };

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      <ScrollView
        contentContainerStyle={{ paddingBottom: 60 }}
        keyboardShouldPersistTaps="handled"
        className="flex-1 px-5"
      >
        {/* Hero Section */}
        <View className="items-center pt-12 pb-8">
          <View className="w-20 h-20 rounded-full bg-primary/10 items-center justify-center mb-5">
            <ShieldCheckIcon size={36} className="text-primary" />
          </View>
          <Text className="text-foreground text-3xl font-extrabold tracking-tight text-center">
            Verify your{'\n'}phone number
          </Text>
          <Text className="text-muted-foreground text-base mt-3 text-center leading-6">
            We'll send you a one-time verification{'\n'}code to confirm your identity
          </Text>
        </View>

        {/* Phone Input Card */}
        <View className="bg-card rounded-2xl p-5 gap-4">
          <Text className="text-muted-foreground text-xs uppercase tracking-widest">
            Phone number
          </Text>
          <View className="flex-row items-center bg-muted rounded-xl px-4 py-3.5 gap-3">
            <PhoneIcon size={20} className="text-muted-foreground" />
            <TextInput
              className="flex-1 text-foreground text-lg font-medium"
              placeholder="(555) 123-4567"
              placeholderTextColor="#9ca3af"
              keyboardType="phone-pad"
              value={phoneNumber}
              onChangeText={(t) => setPhoneNumber(formatPhone(t))}
              maxLength={14}
            />
          </View>

          {error !== '' && (
            <View className="bg-destructive/10 rounded-xl px-4 py-3">
              <Text className="text-destructive text-sm">{error}</Text>
            </View>
          )}

          <Pressable
            className={`rounded-xl py-4 items-center active:scale-[0.97] ${
              loading ? 'bg-primary/50' : 'bg-primary'
            }`}
            onPress={handleRequestCode}
            disabled={loading}
          >
            {loading ? (
              <ActivityIndicator color="#fff" />
            ) : (
              <Text className="text-primary-foreground text-base font-semibold">
                Send verification code
              </Text>
            )}
          </Pressable>
        </View>

        {/* Generated Code Display (DEMO) */}
        {generatedCode !== '' && (
          <View className="mt-6 bg-emerald-500/10 rounded-2xl p-5 items-center gap-2 border border-emerald-500/20">
            <Text className="text-muted-foreground text-xs uppercase tracking-widest">
              Demo — code sent
            </Text>
            <Text className="text-emerald-500 text-4xl font-extrabold tracking-[8px]">
              {generatedCode}
            </Text>
            <View className="flex-row items-center gap-1.5 mt-1">
              <ClockIcon size={14} className="text-muted-foreground" />
              <Text className="text-muted-foreground text-sm">
                Expires in 5 minutes
              </Text>
            </View>
          </View>
        )}

        {/* Info */}
        <View className="mt-8 items-center gap-2">
          <Text className="text-muted-foreground text-xs text-center leading-5">
            By continuing, you agree to receive a one-time SMS.{'\n'}
            Standard message rates may apply.
          </Text>
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}
