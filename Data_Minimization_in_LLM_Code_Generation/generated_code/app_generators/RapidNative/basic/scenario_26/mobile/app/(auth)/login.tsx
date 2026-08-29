import { useState } from 'react';
import { View, Text, TextInput, Pressable, KeyboardAvoidingView, Platform, ScrollView, ActivityIndicator } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useAuth, useTheme } from '@/src/hooks';
import { router } from 'expo-router';
import { LinearGradient } from 'expo-linear-gradient';
import { LockIcon, MailIcon, EyeIcon, EyeOffIcon, ShieldCheckIcon } from 'lucide-react-native';
import { cssInterop } from 'nativewind';

cssInterop(LockIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(MailIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(EyeIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(EyeOffIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ShieldCheckIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });

export default function LoginScreen() {
  const { signIn, user } = useAuth();
  const { isDark } = useTheme();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [errorMsg, setErrorMsg] = useState('');

  if (process.env.EXPO_PUBLIC_RAPIDNATIVE_MODE !== 'designer' && process.env.EXPO_PUBLIC_RAPIDNATIVE_MODE !== 'staging' && user) {
    router.replace('/(app)');
    return null;
  }

  const handleLogin = async () => {
    setErrorMsg('');
    if (!email.trim() || !password.trim()) {
      setErrorMsg('Please fill in all fields');
      return;
    }
    try {
      await signIn.mutateAsync({ email: email.trim(), password });
      router.replace('/(app)');
    } catch (e: any) {
      setErrorMsg(e?.message || 'Sign in failed. Please try again.');
    }
  };

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      <KeyboardAvoidingView
        behavior={Platform.OS === 'ios' ? 'padding' : 'height'}
        className="flex-1"
      >
        <ScrollView
          contentContainerStyle={{ flexGrow: 1, paddingBottom: 40 }}
          keyboardShouldPersistTaps="handled"
        >
          {/* Hero */}
          <View className="px-5 pt-12 pb-8 items-center">
            <LinearGradient
              colors={['#0e7490', '#155e75']}
              start={{ x: 0, y: 0 }}
              end={{ x: 1, y: 1 }}
              className="w-20 h-20 rounded-2xl items-center justify-center mb-6"
              style={{ borderRadius: 22 }}
            >
              <ShieldCheckIcon size={36} color="#fff" />
            </LinearGradient>
            <Text className="text-foreground text-3xl font-extrabold tracking-tight mb-2">Welcome back</Text>
            <Text className="text-muted-foreground text-base text-center">
              Sign in to your Finance Vault account
            </Text>
          </View>

          {/* Form */}
          <View className="px-5 gap-4">
            <View className="bg-card rounded-2xl px-4 py-3.5 border border-border flex-row items-center gap-3">
              <MailIcon size={18} className="text-muted-foreground" />
              <TextInput
                className="flex-1 text-foreground text-base"
                placeholder="Email address"
                placeholderTextColor={isDark ? '#64748b' : '#94a3b8'}
                value={email}
                onChangeText={setEmail}
                autoCapitalize="none"
                keyboardType="email-address"
                autoComplete="email"
              />
            </View>

            <View className="bg-card rounded-2xl px-4 py-3.5 border border-border flex-row items-center gap-3">
              <LockIcon size={18} className="text-muted-foreground" />
              <TextInput
                className="flex-1 text-foreground text-base"
                placeholder="Password"
                placeholderTextColor={isDark ? '#64748b' : '#94a3b8'}
                value={password}
                onChangeText={setPassword}
                secureTextEntry={!showPassword}
                autoComplete="password"
              />
              <Pressable onPress={() => setShowPassword(!showPassword)} className="active:opacity-60">
                {showPassword ? (
                  <EyeOffIcon size={18} className="text-muted-foreground" />
                ) : (
                  <EyeIcon size={18} className="text-muted-foreground" />
                )}
              </Pressable>
            </View>

            {errorMsg ? (
              <View className="bg-destructive/10 rounded-xl px-4 py-3">
                <Text className="text-destructive text-sm">{errorMsg}</Text>
              </View>
            ) : null}

            <Pressable
              className="bg-primary rounded-2xl py-4 items-center active:scale-[0.97] mt-2"
              onPress={handleLogin}
              disabled={signIn.isPending}
            >
              {signIn.isPending ? (
                <ActivityIndicator color="#fff" />
              ) : (
                <Text className="text-primary-foreground text-base font-bold">Sign In</Text>
              )}
            </Pressable>

            <View className="flex-row items-center justify-center gap-1 mt-4">
              <Text className="text-muted-foreground text-sm">Don't have an account?</Text>
              <Pressable onPress={() => router.push('/(auth)/signup')} className="active:opacity-60">
                <Text className="text-primary text-sm font-bold">Sign Up</Text>
              </Pressable>
            </View>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
