import 'package:material_ui/material_ui.dart';
import '../data/dayglass_store.dart';
import '../theme/dayglass_theme.dart';
import '../widgets/quick_capture_sheet.dart';
import 'calendar_screen.dart';
import 'expenses_screen.dart';
import 'goals_screen.dart';
import 'home_screen.dart';
import 'ideas_screen.dart';
import 'progress_screen.dart';
import 'search_screen.dart';
import 'settings_screen.dart';

class AppShell extends StatefulWidget {
  final DayglassStore store;
  const AppShell({super.key, required this.store});

  @override
  State<AppShell> createState() => _AppShellState();
}

class _AppShellState extends State<AppShell> {
  int _index = 0;

  static const _titles = ['Dayglass', 'Calendar', 'Expenses', 'Goals', 'Ideas'];

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    final screens = [
      HomeScreen(
        store: widget.store,
        onNavigateTab: (i) => setState(() => _index = i),
      ),
      CalendarScreen(store: widget.store),
      ExpensesScreen(store: widget.store),
      GoalsScreen(store: widget.store),
      IdeasScreen(store: widget.store),
    ];

    return Scaffold(
      appBar: AppBar(
        title: Text(_titles[_index]),
        actions: [
          IconButton(
            tooltip: 'Progress',
            icon: const Icon(Icons.insights_outlined),
            onPressed: () => Navigator.push(
              context,
              MaterialPageRoute(builder: (_) => ProgressScreen(store: widget.store)),
            ),
          ),
          IconButton(
            tooltip: 'Search',
            icon: const Icon(Icons.search),
            onPressed: () => Navigator.push(
              context,
              MaterialPageRoute(builder: (_) => SearchScreen(store: widget.store)),
            ),
          ),
          IconButton(
            tooltip: 'Settings',
            icon: const Icon(Icons.settings_outlined),
            onPressed: () => Navigator.push(
              context,
              MaterialPageRoute(builder: (_) => SettingsScreen(store: widget.store)),
            ),
          ),
        ],
      ),
      body: screens[_index],
      floatingActionButton: FloatingActionButton(
        backgroundColor: p.accentPurple,
        foregroundColor: Colors.white,
        tooltip: 'Quick Capture',
        onPressed: () => showQuickCaptureSheet(context, widget.store),
        child: const Icon(Icons.add),
      ),
      bottomNavigationBar: NavigationBar(
        backgroundColor: p.bottomBarBg,
        indicatorColor: p.accentPurple.withValues(alpha: 0.2),
        selectedIndex: _index,
        onDestinationSelected: (i) => setState(() => _index = i),
        destinations: const [
          NavigationDestination(
            icon: Icon(Icons.today_outlined),
            selectedIcon: Icon(Icons.today),
            label: 'Today',
          ),
          NavigationDestination(
            icon: Icon(Icons.calendar_month_outlined),
            selectedIcon: Icon(Icons.calendar_month),
            label: 'Calendar',
          ),
          NavigationDestination(
            icon: Icon(Icons.account_balance_wallet_outlined),
            selectedIcon: Icon(Icons.account_balance_wallet),
            label: 'Expenses',
          ),
          NavigationDestination(
            icon: Icon(Icons.flag_outlined),
            selectedIcon: Icon(Icons.flag),
            label: 'Goals',
          ),
          NavigationDestination(
            icon: Icon(Icons.lightbulb_outline),
            selectedIcon: Icon(Icons.lightbulb),
            label: 'Ideas',
          ),
        ],
      ),
    );
  }
}
