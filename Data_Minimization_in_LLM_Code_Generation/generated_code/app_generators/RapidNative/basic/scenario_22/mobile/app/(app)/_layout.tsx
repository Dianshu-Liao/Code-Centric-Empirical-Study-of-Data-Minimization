import { Stack } from 'expo-router';

export default function AppLayout() {
  return (
    <Stack screenOptions={{ headerShown: false }}>
      <Stack.Screen name="index" />
      <Stack.Screen name="notes/index" />
      <Stack.Screen name="notes/[noteId]" />
    </Stack>
  );
}
