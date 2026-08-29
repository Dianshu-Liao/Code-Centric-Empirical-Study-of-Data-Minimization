import { useState } from 'react';
import { View, Text, TextInput, Pressable, KeyboardAvoidingView, ScrollView, Platform } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { router } from 'expo-router';
import { useAuth } from '@/src/hooks';
import { FingerprintIcon, MailIcon, LockIcon, EyeIcon, EyeOffIcon, ShieldIcon, UserPlusIcon } from 'lucide-react-native';
import { cssInterop } from 'nativewind';
import { LinearGradient } from 'expo-linear-gradient';

cssInterop(FingerprintIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(MailIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(LockIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(EyeIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(EyeOffIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ShieldIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(UserPlusIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });

export default function SignupScreen() {
  const { signUp, user } = useAuth();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [confirmPassword, setConfirmPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [error, setError] = useState('');

  if (process.env.EXPO_PUBLIC_RAPIDNATIVE_MODE !== 'designer' && process.env.EXPO_PUBLIC_RAPIDNATIVE_MODE !== 'staging' && user) {
    router.replace('/(app)');
    return null;
  }

  const handleSignup = async () => {
    setError('');
    if (!email.trim() || !password.trim() || !confirmPassword.trim()) {
      setError('Please fill in all fields');
      return;
    }
    if (password !== confirmPassword) {
      setError('Passwords do not match');
      return;
    }
    if (password.length < 6) {
      setError('Password must be at least 6 characters');
      return;
    }
    try {
      await signUp.mutateAsync({ email: email.trim(), password });
      router.replace('/(app)');
    } catch (e: any) {
      setError(e?.message || 'Signup failed');
    }
  };

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      <KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : 'height'} className="flex-1">
        <ScrollView contentContainerStyle={{ flexGrow: 1, justifyContent: 'center', paddingHorizontal: 24 }} keyboardShouldPersistTaps="handled">
          {/* Hero */}
          <View className="items-center mb-10">
            <LinearGradient
              colors={['rgba(6,182,212,0.15)', 'rgba(6,182,212,0.02)']}
              style={{
                width: 96,
                height: 96,
                borderRadius: 48,
                alignItems: 'center',
                justifyContent: 'center',
                marginBottom: 24,
              }}
            >
              <UserPlusIcon size={40} className="text-primary" />
            </LinearGradient>
            <Text className="text-foreground text-3xl font-extrabold tracking-tight mb-2">Create Account</Text>
            <Text className="text-muted-foreground text-sm text-center">Secure your private notes vault</Text>
          </View>

          {/* Form */}
          <View className="gap-4">
            <View className="flex-row items-center bg-card rounded-xl px-4 py-3.5 gap-3 border border-border">
              <MailIcon size={18} className="text-muted-foreground" />
              <TextInput
                className="flex-1 text-foreground text-base"
                placeholder="Email"
                placeholderTextColor="#6b7280"
                value={email}
                onChangeText={setEmail}
                autoCapitalize="none"
                keyboardType="email-address"
                autoCorrect={false}
              />
            </View>

            <View className="flex-row items-center bg-card rounded-xl px-4 py-3.5 gap-3 border border-border">
              <LockIcon size={18} className="text-muted-foreground" />
              <TextInput
                className="flex-1 text-foreground text-base"
                placeholder="Password (min 6 characters)"
                placeholderTextColor="#6b7280"
                value={password}
                onChangeText={setPassword}
                secureTextEntry={!showPassword}
                autoCapitalize="none"
              />
              <Pressable onPress={() => setShowPassword(!showPassword)} className="p-1 active:opacity-60">
                {showPassword ? (
                  <EyeOffIcon size={18} className="text-muted-foreground" />
                ) : (
                  <EyeIcon size={18} className="text-muted-foreground" />
                )}
              </Pressable>
            </View>

            <View className="flex-row items-center bg-card rounded-xl px-4 py-3.5 gap-3 border border-border">
              <LockIcon size={18} className="text-muted-foreground" />
              <TextInput
                className="flex-1 text-foreground text-base"
                placeholder="Confirm password"
                placeholderTextColor="#6b7280"
                value={confirmPassword}
                onChangeText={setConfirmPassword}
                secureTextEntry
                autoCapitalize="none"
              />
            </View>

            {error ? (
              <Text className="text-destructive text-sm text-center">{error}</Text>
            ) : null}

            <Pressable
              onPress={handleSignup}
              disabled={signUp.isPending}
              className="bg-primary rounded-xl py-3.5 items-center mt-2 active:scale-[0.97]"
            >
              {signUp.isPending ? (
                <Text className="text-primary-foreground font-semibold text-base">Creating account...</Text>
              ) : (
                <Text className="text-primary-foreground font-semibold text-base">Create Account</Text>
              )}
            </Pressable>
          </View>

          {/* Footer */}
          <View className="flex-row justify-center mt-8 gap-1">
            <Text className="text-muted-foreground text-sm">Already have an account?</Text>
            <Pressable onPress={() => router.push('/(auth)/login')} className="active:opacity-60">
              <Text className="text-primary font-semibold text-sm">Sign In</Text>
            </Pressable>
          </View>
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}
