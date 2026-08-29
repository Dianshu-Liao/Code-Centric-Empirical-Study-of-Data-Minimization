import { View, Text, ScrollView, RefreshControl, Pressable, ActivityIndicator } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useQuery } from '@tanstack/react-query';
import { useApp, useAuth, useTheme } from '@/src/hooks';
import { router } from 'expo-router';
import { LinearGradient } from 'expo-linear-gradient';
import {
  WalletIcon,
  ArrowDownIcon,
  ArrowUpIcon,
  ChevronRightIcon,
  BanknoteIcon,
  PiggyBankIcon,
  CreditCardIcon,
  TrendingUpIcon,
  ShieldCheckIcon,
  LaptopIcon,
  SmartphoneIcon,
  CircleDotIcon,
  CircleIcon,
} from 'lucide-react-native';
import { cssInterop } from 'nativewind';

cssInterop(WalletIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ArrowDownIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ArrowUpIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ChevronRightIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(BanknoteIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(PiggyBankIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(CreditCardIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(TrendingUpIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ShieldCheckIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(LaptopIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(SmartphoneIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(CircleDotIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(CircleIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });

const ACCOUNT_ICONS: Record<string, React.ComponentType<any>> = {
  checking: BanknoteIcon,
  savings: PiggyBankIcon,
  credit: CreditCardIcon,
  investment: TrendingUpIcon,
};

const ACCOUNT_COLORS: Record<string, string> = {
  checking: '#0ea5e9',
  savings: '#22c55e',
  credit: '#f43f5e',
  investment: '#a78bfa',
};

function formatCurrency(amount: number): string {
  const abs = Math.abs(amount);
  const formatted = new Intl.NumberFormat('en-US', { style: 'currency', currency: 'USD' }).format(abs);
  return amount < 0 ? '-' + formatted : formatted;
}

function timeAgo(dateStr: string): string {
  const now = Date.now();
  const diff = now - new Date(dateStr).getTime();
  const mins = Math.floor(diff / 60000);
  if (mins < 60) return mins <= 1 ? 'just now' : `${mins}m ago`;
  const hours = Math.floor(mins / 60);
  if (hours < 24) return `${hours}h ago`;
  const days = Math.floor(hours / 24);
  if (days < 7) return `${days}d ago`;
  return new Date(dateStr).toLocaleDateString('en-US', { month: 'short', day: 'numeric' });
}

export default function DashboardScreen() {
  const { client } = useApp();
  const { user } = useAuth();
  const { isDark } = useTheme();

  const accountsQuery = useQuery({
    queryKey: ['accounts', user?.id],
    queryFn: async () => {
      const { data, error } = await client.from('accounts').select('*').order('created_at', { ascending: true });
      if (error) throw error;
      return data ?? [];
    },
    enabled: !!user?.id,
  });

  const transactionsQuery = useQuery({
    queryKey: ['transactions', user?.id],
    queryFn: async () => {
      const { data, error } = await client
        .from('transactions')
        .select('*')
        .order('transaction_date', { ascending: false })
        .limit(6);
      if (error) throw error;
      return data ?? [];
    },
    enabled: !!user?.id,
  });

  const sessionsQuery = useQuery({
    queryKey: ['sessions', user?.id],
    queryFn: async () => {
      const { data, error } = await client
        .from('sessions')
        .select('*')
        .order('login_at', { ascending: false })
        .limit(5);
      if (error) throw error;
      return data ?? [];
    },
    enabled: !!user?.id,
  });

  const accounts = accountsQuery.data ?? [];
  const transactions = transactionsQuery.data ?? [];
  const sessions = sessionsQuery.data ?? [];

  const totalBalance = accounts.reduce((sum, a) => sum + Number(a.balance), 0);
  const activeSession = sessions.find((s) => s.is_active);
  const isRefreshing = accountsQuery.isFetching || transactionsQuery.isFetching || sessionsQuery.isFetching;

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      <ScrollView
        contentContainerStyle={{ paddingBottom: 120 }}
        showsVerticalScrollIndicator={false}
        refreshControl={
          <RefreshControl
            refreshing={isRefreshing}
            onRefresh={() => {
              accountsQuery.refetch();
              transactionsQuery.refetch();
              sessionsQuery.refetch();
            }}
            tintColor={isDark ? '#22d3ee' : '#0e7490'}
          />
        }
      >
        {/* Header */}
        <View className="px-5 pt-2 pb-4 flex-row items-center justify-between">
          <View className="gap-1">
            <Text className="text-muted-foreground text-sm">Good morning</Text>
            <Text className="text-foreground text-3xl font-extrabold tracking-tight">Dashboard</Text>
          </View>
          <View className="w-11 h-11 rounded-full bg-primary/15 items-center justify-center">
            <ShieldCheckIcon size={22} className="text-primary" />
          </View>
        </View>

        {/* Total Balance Hero */}
        <View className="px-5 mb-6">
          <LinearGradient
            colors={['#0e7490', '#155e75', '#164e63']}
            start={{ x: 0, y: 0 }}
            end={{ x: 1, y: 1 }}
            style={{ borderRadius: 24, padding: 24 }}
          >
            <View className="flex-row items-center justify-between mb-3">
              <View className="flex-row items-center gap-2">
                <WalletIcon size={18} color="rgba(255,255,255,0.8)" />
                <Text className="text-white/70 text-xs uppercase tracking-[2px]">Total Balance</Text>
              </View>
              <View className="bg-white/20 px-2.5 py-1 rounded-full">
                <Text className="text-white text-[11px] font-semibold">USD</Text>
              </View>
            </View>
            <Text className="text-white text-5xl font-extrabold tracking-tight">
              {formatCurrency(totalBalance)}
            </Text>
            <View className="flex-row gap-4 mt-4">
              {accounts.slice(0, 4).map((acc) => (
                <View key={acc.id} className="flex-row items-center gap-1.5">
                  <View
                    className="w-2 h-2 rounded-full"
                    style={{ backgroundColor: ACCOUNT_COLORS[acc.type] || '#6b7280' }}
                  />
                  <Text className="text-white/60 text-[11px]">{acc.name.split(' ')[0]}</Text>
                </View>
              ))}
            </View>
          </LinearGradient>
        </View>

        {/* Accounts */}
        <View className="px-5 mb-6">
          <View className="flex-row items-center justify-between mb-3">
            <Text className="text-foreground text-lg font-bold">Accounts</Text>
            <Text className="text-primary text-sm font-semibold">{accounts.length} active</Text>
          </View>
          <View className="gap-3">
            {accounts.map((acc) => {
              const Icon = ACCOUNT_ICONS[acc.type] || BanknoteIcon;
              const color = ACCOUNT_COLORS[acc.type] || '#6b7280';
              const isNegative = Number(acc.balance) < 0;
              return (
                <Pressable
                  key={acc.id}
                  className="bg-card rounded-2xl p-4 flex-row items-center gap-4 active:scale-[0.98]"
                  onPress={() => router.push('/accounts/' + acc.id)}
                >
                  <View
                    className="w-12 h-12 rounded-2xl items-center justify-center"
                    style={{ backgroundColor: color + '18' }}
                  >
                    <Icon size={22} color={color} />
                  </View>
                  <View className="flex-1 min-w-0">
                    <Text className="text-foreground text-base font-semibold" numberOfLines={1}>
                      {acc.name}
                    </Text>
                    <Text className="text-muted-foreground text-xs mt-0.5">{acc.institution}</Text>
                  </View>
                  <View className="items-end gap-0.5">
                    <Text className={`text-base font-bold ${isNegative ? 'text-destructive' : 'text-foreground'}`}>
                      {formatCurrency(Number(acc.balance))}
                    </Text>
                    <View
                      className="px-2 py-0.5 rounded-full"
                      style={{ backgroundColor: color + '20' }}
                    >
                      <Text className="text-[10px] font-semibold capitalize" style={{ color }}>
                        {acc.type}
                      </Text>
                    </View>
                  </View>
                  <ChevronRightIcon size={16} className="text-muted-foreground" />
                </Pressable>
              );
            })}
          </View>
        </View>

        {/* Recent Transactions */}
        <View className="mb-6">
          <View className="px-5 flex-row items-center justify-between mb-3">
            <Text className="text-foreground text-lg font-bold">Recent Activity</Text>
          </View>
          {transactions.length === 0 ? (
            <View className="mx-5 bg-card rounded-2xl p-8 items-center gap-3">
              <View className="w-14 h-14 rounded-full bg-muted items-center justify-center">
                <BanknoteIcon size={26} className="text-muted-foreground" />
              </View>
              <Text className="text-foreground text-base font-semibold">No transactions yet</Text>
              <Text className="text-muted-foreground text-sm text-center">
                Your recent transactions will appear here
              </Text>
            </View>
          ) : (
            <View className="mx-5 bg-card rounded-2xl overflow-hidden">
              {transactions.map((txn, i) => {
                const account = accounts.find((a) => a.id === txn.account_id);
                const isCredit = txn.type === 'credit';
                return (
                  <Pressable
                    key={txn.id}
                    className={`flex-row items-center gap-3 px-4 py-3.5 active:bg-muted/40 ${i < transactions.length - 1 ? 'border-b border-border' : ''}`}
                  >
                    <View
                      className={`w-10 h-10 rounded-xl items-center justify-center ${isCredit ? 'bg-emerald-500/15' : 'bg-muted'}`}
                    >
                      {isCredit ? (
                        <ArrowDownIcon size={18} className="text-emerald-500" />
                      ) : (
                        <ArrowUpIcon size={18} className="text-muted-foreground" />
                      )}
                    </View>
                    <View className="flex-1 min-w-0">
                      <Text className="text-foreground text-sm font-semibold" numberOfLines={1}>
                        {txn.description}
                      </Text>
                      <Text className="text-muted-foreground text-xs mt-0.5">
                        {txn.category} · {account?.name ?? 'Unknown'} · {timeAgo(txn.transaction_date)}
                      </Text>
                    </View>
                    <Text className={`text-sm font-bold ${isCredit ? 'text-emerald-500' : 'text-foreground'}`}>
                      {isCredit ? '+' : '-'}{formatCurrency(Math.abs(Number(txn.amount)))}
                    </Text>
                  </Pressable>
                );
              })}
            </View>
          )}
        </View>

        {/* Active Sessions */}
        <View className="px-5 mb-6">
          <View className="flex-row items-center justify-between mb-3">
            <Text className="text-foreground text-lg font-bold">Sessions</Text>
            {activeSession && (
              <View className="flex-row items-center gap-1.5">
                <View className="w-2 h-2 rounded-full bg-emerald-500" />
                <Text className="text-emerald-500 text-xs font-semibold">Active now</Text>
              </View>
            )}
          </View>
          <View className="bg-card rounded-2xl overflow-hidden">
            {sessions.map((sess, i) => {
              const isActive = sess.is_active;
              const isMobile = sess.device_info?.toLowerCase().includes('android') || sess.device_info?.toLowerCase().includes('iphone');
              return (
                <View
                  key={sess.id}
                  className={`flex-row items-center gap-3 px-4 py-3.5 ${i < sessions.length - 1 ? 'border-b border-border' : ''}`}
                >
                  <View className={`w-10 h-10 rounded-xl items-center justify-center ${isActive ? 'bg-emerald-500/15' : 'bg-muted'}`}>
                    {isMobile ? (
                      <SmartphoneIcon size={18} className={isActive ? 'text-emerald-500' : 'text-muted-foreground'} />
                    ) : (
                      <LaptopIcon size={18} className={isActive ? 'text-emerald-500' : 'text-muted-foreground'} />
                    )}
                  </View>
                  <View className="flex-1 min-w-0">
                    <Text className="text-foreground text-sm font-semibold" numberOfLines={1}>
                      {sess.device_info || 'Unknown device'}
                    </Text>
                    <Text className="text-muted-foreground text-xs mt-0.5">
                      {isActive ? 'Active since ' : 'Last active '}{timeAgo(sess.login_at)}
                      {sess.ip_address ? ` · IP ${sess.ip_address}` : ''}
                    </Text>
                  </View>
                  {isActive ? (
                    <CircleDotIcon size={16} className="text-emerald-500" />
                  ) : (
                    <CircleIcon size={16} className="text-muted-foreground" />
                  )}
                </View>
              );
            })}
          </View>
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}
