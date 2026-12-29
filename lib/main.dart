import 'package:material_ui/material_ui.dart';
import 'data/dayglass_store.dart';
import 'models/enums.dart';
import 'screens/app_shell.dart';
import 'theme/dayglass_theme.dart';

void main() {
  WidgetsFlutterBinding.ensureInitialized();
  runApp(const DayglassApp());
}

class DayglassApp extends StatefulWidget {
  const DayglassApp({super.key});

  @override
  State<DayglassApp> createState() => _DayglassAppState();
}

class _DayglassAppState extends State<DayglassApp> {
  final DayglassStore _store = DayglassStore();

  @override
  void initState() {
    super.initState();
    _store.init();
  }

  @override
  void dispose() {
    _store.dispose();
    super.dispose();
  }

  ThemeMode _resolveThemeMode(ThemeModeOption option) => switch (option) {
        ThemeModeOption.dark => ThemeMode.dark,
        ThemeModeOption.light => ThemeMode.light,
        ThemeModeOption.system => ThemeMode.system,
      };

  @override
  Widget build(BuildContext context) {
    return AnimatedBuilder(
      animation: _store,
      builder: (context, _) => MaterialApp(
        title: 'Dayglass',
        debugShowCheckedModeBanner: false,
        theme: DayglassPalette.light.toThemeData(),
        darkTheme: DayglassPalette.dark.toThemeData(),
        themeMode: _resolveThemeMode(_store.prefs.themeMode),
        home: _store.isLoading
            ? const Scaffold(body: Center(child: CircularProgressIndicator()))
            : AppShell(store: _store),
      ),
    );
  }
}
