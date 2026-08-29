import { View, Text, ScrollView, RefreshControl, Pressable } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { useQuery, useQueryClient } from '@tanstack/react-query';
import { useApp, useAuth, useTheme } from '@/src/hooks';
import { router, useLocalSearchParams } from 'expo-router';
import { LinearGradient } from 'expo-linear-gradient';
import {
  ArrowLeftIcon,
  ArrowDownIcon,
  ArrowUpIcon,
  BanknoteIcon,
  PiggyBankIcon,
  CreditCardIcon,
  TrendingUpIcon,
  CopyIcon,
  Building2Icon,
  HashIcon,
} from 'lucide-react-native';
import { cssInterop } from 'nativewind';

cssInterop(ArrowLeftIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ArrowDownIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(ArrowUpIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(BanknoteIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(PiggyBankIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(CreditCardIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(TrendingUpIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(CopyIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(Building2Icon, { className: { target: 'style', nativeStyleToProp: { color: true } } });
cssInterop(HashIcon, { className: { target: 'style', nativeStyleToProp: { color: true } } });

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

export default function AccountDetailScreen() {
  const { accountId } = useLocalSearchParams<{ accountId: string }>();
  const { client } = useApp();
  const { user } = useAuth();
  const { isDark } = useTheme();

  const accountQuery = useQuery({
    queryKey: ['account', accountId],
    queryFn: async () => {
      const { data, error } = await client.from('accounts').select('*').eq('id', accountId).single();
      if (error) throw error;
      return data;
    },
    enabled: !!accountId,
  });

  const transactionsQuery = useQuery({
    queryKey: ['transactions', accountId],
    queryFn: async () => {
      const { data, error } = await client
        .from('transactions')
        .select('*')
        .eq('account_id', accountId)
        .order('transaction_date', { ascending: false })
        .limit(20);
      if (error) throw error;
      return data ?? [];
    },
    enabled: !!accountId,
  });

  const account = accountQuery.data;
  const transactions = transactionsQuery.data ?? [];
  const isRefreshing = accountQuery.isFetching || transactionsQuery.isFetching;

  if (accountQuery.isLoading) {
    return (
      <SafeAreaView edges={['top']} className="flex-1 bg-background items-center justify-center">
        <Text className="text-muted-foreground text-sm">Loading account...</Text>
      </SafeAreaView>
    );
  }

  if (!account) {
    return (
      <SafeAreaView edges={['top']} className="flex-1 bg-background items-center justify-center gap-3">
        <Text className="text-foreground text-lg font-semibold">Account not found</Text>
        <Pressable
          className="bg-primary rounded-xl px-5 py-3 active:scale-[0.97]"
          onPress={() => router.back()}
        >
          <Text className="text-primary-foreground font-semibold">Go back</Text>
        </Pressable>
      </SafeAreaView>
    );
  }

  const Icon = ACCOUNT_ICONS[account.type] || BanknoteIcon;
  const color = ACCOUNT_COLORS[account.type] || '#6b7280';
  const isNegative = Number(account.balance) < 0;

  const totalCredits = transactions
    .filter((t) => t.type === 'credit')
    .reduce((sum, t) => sum + Number(t.amount), 0);
  const totalDebits = transactions
    .filter((t) => t.type === 'debit')
    .reduce((sum, t) => sum + Number(t.amount), 0);

  return (
    <SafeAreaView edges={['top']} className="flex-1 bg-background">
      <ScrollView
        contentContainerStyle={{ paddingBottom: 100 }}
        showsVerticalScrollIndicator={false}
        refreshControl={
          <RefreshControl
            refreshing={isRefreshing}
            onRefresh={() => {
              accountQuery.refetch();
              transactionsQuery.refetch();
            }}
            tintColor={isDark ? '#22d3ee' : '#0e7490'}
          />
        }
      >
        {/* Header */}
        <View className="px-5 pt-2 pb-4 flex-row items-center gap-3">
          <Pressable
            className="w-10 h-10 rounded-full bg-card items-center justify-center active:scale-[0.95]"
            onPress={() => router.back()}
          >
            <ArrowLeftIcon size={20} className="text-foreground" />
          </Pressable>
          <View className="flex-1 min-w-0">
            <Text className="text-muted-foreground text-xs uppercase tracking-[2px]">Account</Text>
            <Text className="text-foreground text-2xl font-extrabold tracking-tight" numberOfLines={1}>
              {account.name}
            </Text>
          </View>
          <View
            className="px-3 py-1 rounded-full"
            style={{ backgroundColor: color + '20' }}
          >
            <Text className="text-xs font-semibold capitalize" style={{ color }}>
              {account.type}
            </Text>
          </View>
        </View>

        {/* Balance Hero */}
        <View className="px-5 mb-6">
          <LinearGradient
            colors={isNegative ? ['#dc2626', '#991b1b'] : ['#0e7490', '#155e75', '#164e63']}
            start={{ x: 0, y: 0 }}
            end={{ x: 1, y: 1 }}
            style={{ borderRadius: 24, padding: 24 }}
          >
            <Text className="text-white/70 text-xs uppercase tracking-[2px] mb-2">Current Balance</Text>
            <Text className="text-white text-5xl font-extrabold tracking-tight">
              {formatCurrency(Number(account.balance))}
            </Text>
            <View className="flex-row gap-6 mt-5 pt-4 border-t border-white/15">
              <View className="gap-1">
                <View className="flex-row items-center gap-1">
                  <ArrowDownIcon size={12} color="rgba(255,255,255,0.6)" />
                  <Text className="text-white/50 text-[10px] uppercase tracking-wider">Credits</Text>
                </View>
                <Text className="text-white text-base font-bold">{formatCurrency(totalCredits)}</Text>
              </View>
              <View className="gap-1">
                <View className="flex-row items-center gap-1">
                  <ArrowUpIcon size={12} color="rgba(255,255,255,0.6)" />
                  <Text className="text-white/50 text-[10px] uppercase tracking-wider">Debits</Text>
                </View>
                <Text className="text-white text-base font-bold">{formatCurrency(totalDebits)}</Text>
              </View>
            </View>
          </LinearGradient>
        </View>

        {/* Account Info */}
        <View className="px-5 mb-6">
          <Text className="text-muted-foreground text-[11px] uppercase tracking-[2px] mb-3">Account Details</Text>
          <View className="bg-card rounded-2xl overflow-hidden">
            {account.institution ? (
              <View className="flex-row items-center gap-3 px-4 py-3.5 border-b border-border">
                <Building2Icon size={18} className="text-muted-foreground" />
                <Text className="text-muted-foreground text-sm">Institution</Text>
                <View className="flex-1" />
                <Text className="text-foreground text-sm font-semibold">{account.institution}</Text>
              </View>
            ) : null}
            {account.account_number ? (
              <View className="flex-row items-center gap-3 px-4 py-3.5 border-b border-border">
                <HashIcon size={18} className="text-muted-foreground" />
                <Text className="text-muted-foreground text-sm">Account Number</Text>
                <View className="flex-1" />
                <Text className="text-foreground text-sm font-mono">{account.account_number}</Text>
              </View>
            ) : null}
            <View className="flex-row items-center gap-3 px-4 py-3.5">
              <View className="w-[18px] h-[18px] rounded-full" style={{ backgroundColor: color }} />
              <Text className="text-muted-foreground text-sm">Type</Text>
              <View className="flex-1" />
              <Text className="text-foreground text-sm font-semibold capitalize">{account.type}</Text>
            </View>
          </View>
        </View>

        {/* Transactions */}
        <View>
          <View className="px-5 flex-row items-center justify-between mb-3">
            <Text className="text-foreground text-lg font-bold">Transactions</Text>
            <Text className="text-muted-foreground text-sm">{transactions.length} entries</Text>
          </View>
          {transactions.length === 0 ? (
            <View className="mx-5 bg-card rounded-2xl p-8 items-center gap-3">
              <View className="w-14 h-14 rounded-full bg-muted items-center justify-center">
                <BanknoteIcon size={26} className="text-muted-foreground" />
              </View>
              <Text className="text-foreground text-base font-semibold">No transactions</Text>
              <Text className="text-muted-foreground text-sm text-center">
                Transactions for this account will appear here
              </Text>
            </View>
          ) : (
            <View className="mx-5 bg-card rounded-2xl overflow-hidden">
              {transactions.map((txn, i) => {
                const isCredit = txn.type === 'credit';
                return (
                  <View
                    key={txn.id}
                    className={`flex-row items-center gap-3 px-4 py-3.5 ${i < transactions.length - 1 ? 'border-b border-border' : ''}`}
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
                        {txn.category} · {timeAgo(txn.transaction_date)}
                      </Text>
                    </View>
                    <Text className={`text-sm font-bold ${isCredit ? 'text-emerald-500' : 'text-foreground'}`}>
                      {isCredit ? '+' : '-'}{formatCurrency(Math.abs(Number(txn.amount)))}
                    </Text>
                  </View>
                );
              })}
            </View>
          )}
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}
