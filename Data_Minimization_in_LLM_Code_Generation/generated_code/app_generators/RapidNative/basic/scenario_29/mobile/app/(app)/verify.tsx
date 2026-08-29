import { useState, useRef, useEffect } from 'react';
import {
  View,
  Text,
  TextInput,
  Pressable,
  ActivityIndicator,
  ScrollView,
  Keyboard,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useRouter, useLocalSearchParams } from 'expo-router';
import { ArrowLeftIcon, CheckCircleIcon, XCircleIcon } from 'lucide-react-native';
import { cssInterop } from 'nativewind';
import { useApp } from '@/src/hooks';

cssInterop(ArrowLeftIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(CheckCircleIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(XCircleIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });

export default function VerifyCodeScreen() {
  const { client } = useApp();
  const router = useRouter();
  const { phone, code: prefilledCode } = useLocalSearchParams<{
    phone: string;
    code?: string;
  }>();

  const [digits, setDigits] = useState<string[]>(['', '', '', '', '', '']);
  const [loading, setLoading] = useState(false);
  const [status, setStatus] = useState<'idle' | 'success' | 'error'>('idle');
  const [errorMsg, setErrorMsg] = useState('');
  const [countdown, setCountdown] = useState(300);

  const inputRefs = useRef<(TextInput | null)[]>([]);

  useEffect(() => {
    const timer = setInterval(() => {
      setCountdown((prev) => (prev > 0 ? prev - 1 : 0));
    }, 1000);
    return () => clearInterval(timer);
  }, []);

  const handleDigitChange = (text: string, index: number) => {
    const newDigits = [...digits];
    newDigits[index] = text.replace(/\D/g, '').slice(-1);
    setDigits(newDigits);
    setStatus('idle');
    setErrorMsg('');

    if (text && index < 5) {
      inputRefs.current[index + 1]?.focus();
    }

    // Auto-verify when all 6 digits are entered
    if (newDigits.every((d) => d !== '') && index === 5) {
      setTimeout(() => verifyCode(newDigits.join('')), 300);
    }
  };

  const handleKeyPress = (key: string, index: number) => {
    if (key === 'Backspace' && !digits[index] && index > 0) {
      inputRefs.current[index - 1]?.focus();
    }
  };

  const verifyCode = async (code?: string) => {
    const finalCode = code || digits.join('');
    if (finalCode.length !== 6) return;

    Keyboard.dismiss();
    setLoading(true);
    setStatus('idle');
    setErrorMsg('');

    try {
      const { data, error } = await client
        .from('verification_codes')
        .select('*')
        .eq('phone_number', phone!)
        .eq('code', finalCode)
        .eq('used', false)
        .order('created_at', { ascending: false })
        .limit(1);

      if (error) throw error;

      if (!data || data.length === 0) {
        setStatus('error');
        setErrorMsg('Invalid verification code. Please try again.');
        setDigits(['', '', '', '', '', '']);
        inputRefs.current[0]?.focus();
        return;
      }

      const record = data[0];
      if (new Date(record.expires_at) < new Date()) {
        setStatus('error');
        setErrorMsg('This code has expired. Please request a new one.');
        setDigits(['', '', '', '', '', '']);
        return;
      }

      // Mark as used
      await client.from('verification_codes').update({ used: true }).eq('id', record.id);

      setStatus('success');
    } catch (e: any) {
      setStatus('error');
      setErrorMsg(e.message || 'Verification failed');
    } finally {
      setLoading(false);
    }
  };

  const handleResend = () => {
    router.back();
  };

  const minutes = Math.floor(countdown / 60);
  const seconds = countdown % 60;

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      <ScrollView
        contentContainerStyle={{ paddingBottom: 60 }}
        keyboardShouldPersistTaps="handled"
        className="flex-1 px-5"
      >
        {/* Back Button */}
        <Pressable
          onPress={() => router.back()}
          className="w-10 h-10 rounded-full bg-muted items-center justify-center active:scale-[0.97]"
        >
          <ArrowLeftIcon size={20} className="text-foreground" />
        </Pressable>

        {/* Hero */}
        <View className="items-center pt-8 pb-8">
          <Text className="text-foreground text-3xl font-extrabold tracking-tight text-center">
            Enter verification{'\n'}code
          </Text>
          <Text className="text-muted-foreground text-base mt-3 text-center">
            A 6-digit code was sent to
          </Text>
          <Text className="text-foreground text-lg font-semibold mt-1">
            {phone || '(555) 123-4567'}
          </Text>
        </View>

        {/* Digit Inputs */}
        <View className="flex-row justify-center gap-3 mb-8">
          {digits.map((digit, i) => (
            <View
              key={i}
              className={`w-[48px] h-[60px] rounded-xl items-center justify-center border-2 ${
                status === 'success'
                  ? 'border-emerald-500 bg-emerald-500/10'
                  : status === 'error'
                  ? 'border-destructive bg-destructive/10'
                  : digit
                  ? 'border-primary bg-primary/5'
                  : 'border-border bg-card'
              }`}
            >
              <TextInput
                ref={(ref) => {
                  inputRefs.current[i] = ref;
                }}
                className="text-foreground text-2xl font-extrabold text-center w-full h-full"
                keyboardType="number-pad"
                maxLength={1}
                value={digit}
                onChangeText={(t) => handleDigitChange(t, i)}
                onKeyPress={({ nativeEvent }) => handleKeyPress(nativeEvent.key, i)}
                caretHidden
                selectTextOnFocus
              />
            </View>
          ))}
        </View>

        {/* Status Messages */}
        {status === 'success' && (
          <View className="bg-emerald-500/10 rounded-2xl p-5 items-center gap-2 border border-emerald-500/20 mb-4">
            <View className="w-14 h-14 rounded-full bg-emerald-500/20 items-center justify-center">
              <CheckCircleIcon size={28} className="text-emerald-500" />
            </View>
            <Text className="text-emerald-500 text-lg font-bold">Verification successful!</Text>
            <Text className="text-muted-foreground text-sm text-center">
              Your phone number has been verified.
            </Text>
          </View>
        )}

        {status === 'error' && (
          <View className="bg-destructive/10 rounded-2xl p-5 items-center gap-2 border border-destructive/20 mb-4">
            <View className="w-14 h-14 rounded-full bg-destructive/20 items-center justify-center">
              <XCircleIcon size={28} className="text-destructive" />
            </View>
            <Text className="text-destructive text-base font-bold">Verification failed</Text>
            <Text className="text-muted-foreground text-sm text-center">{errorMsg}</Text>
          </View>
        )}

        {/* Verify Button */}
        {status !== 'success' && (
          <Pressable
            className={`rounded-xl py-4 items-center active:scale-[0.97] mb-6 ${
              digits.some((d) => !d) || loading ? 'bg-primary/40' : 'bg-primary'
            }`}
            onPress={() => verifyCode()}
            disabled={digits.some((d) => !d) || loading}
          >
            {loading ? (
              <ActivityIndicator color="#fff" />
            ) : (
              <Text className="text-primary-foreground text-base font-semibold">
                Verify code
              </Text>
            )}
          </Pressable>
        )}

        {/* Resend */}
        <View className="items-center gap-2">
          {countdown > 0 ? (
            <View className="flex-row items-center gap-1.5">
              <Text className="text-muted-foreground text-sm">Resend code in</Text>
              <Text className="text-foreground text-sm font-mono font-semibold">
                {minutes}:{seconds.toString().padStart(2, '0')}
              </Text>
            </View>
          ) : (
            <Pressable onPress={handleResend} className="active:opacity-60">
              <Text className="text-primary text-sm font-semibold">Resend code</Text>
            </Pressable>
          )}
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}
