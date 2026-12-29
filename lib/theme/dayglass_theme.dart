import 'package:material_ui/material_ui.dart';

/// Strictly Neumorphic palette matching Dayglass Android (Color.kt).
class DayglassPalette {
  final bool isDark;
  final Color backgroundBase;
  final Color surface;
  final Color surfaceElevated;
  final Color border;
  final Color highlight;
  final Color neuLightShadow;
  final Color neuDarkShadow;
  final Color textPrimary;
  final Color textSecondary;
  final Color textMuted;
  final Color accentPurple;
  final Color accentBlue;
  final Color accentTeal;
  final Color statusSuccess;
  final Color statusWarning;
  final Color statusDanger;
  final Color bottomBarBg;

  const DayglassPalette({
    required this.isDark,
    required this.backgroundBase,
    required this.surface,
    required this.surfaceElevated,
    required this.border,
    required this.highlight,
    required this.neuLightShadow,
    required this.neuDarkShadow,
    required this.textPrimary,
    required this.textSecondary,
    required this.textMuted,
    required this.accentPurple,
    required this.accentBlue,
    required this.accentTeal,
    required this.statusSuccess,
    required this.statusWarning,
    required this.statusDanger,
    required this.bottomBarBg,
  });

  static const dark = DayglassPalette(
    isDark: true,
    backgroundBase: Color(0xFF1A1E27),
    surface: Color(0xFF222733),
    surfaceElevated: Color(0xFF282E3C),
    border: Color(0xFF424C61),
    highlight: Color(0xFF2B3242),
    neuLightShadow: Color(0xFF343C4F),
    neuDarkShadow: Color(0xFF0E1117),
    textPrimary: Color(0xFFF3F6FC),
    textSecondary: Color(0xFFC0C8DA),
    textMuted: Color(0xFF939DB3),
    accentPurple: Color(0xFF9B8FFF),
    accentBlue: Color(0xFF64B5F6),
    accentTeal: Color(0xFF4FD1C5),
    statusSuccess: Color(0xFF34D399),
    statusWarning: Color(0xFFFBBF24),
    statusDanger: Color(0xFFF87171),
    bottomBarBg: Color(0xFF222733),
  );

  static const light = DayglassPalette(
    isDark: false,
    backgroundBase: Color(0xFFE6EAF2),
    surface: Color(0xFFE6EAF2),
    surfaceElevated: Color(0xFFECEFF6),
    border: Color(0xFFF7F9FD),
    highlight: Color(0xFFDDE3EE),
    neuLightShadow: Color(0xE6FFFFFF),
    neuDarkShadow: Color(0xFFC1C9D8),
    textPrimary: Color(0xFF1D2230),
    textSecondary: Color(0xFF525B70),
    textMuted: Color(0xFF7D869B),
    accentPurple: Color(0xFF6C5CE7),
    accentBlue: Color(0xFF3B82F6),
    accentTeal: Color(0xFF0D9488),
    statusSuccess: Color(0xFF059669),
    statusWarning: Color(0xFFD97706),
    statusDanger: Color(0xFFDC2626),
    bottomBarBg: Color(0xFFE6EAF2),
  );

  static DayglassPalette of(BuildContext context) {
    return Theme.of(context).brightness == Brightness.dark ? dark : light;
  }

  ThemeData toThemeData() {
    final scheme = ColorScheme(
      brightness: isDark ? Brightness.dark : Brightness.light,
      primary: accentPurple,
      onPrimary: Colors.white,
      secondary: accentTeal,
      onSecondary: isDark ? Colors.black : Colors.white,
      error: statusDanger,
      onError: Colors.white,
      surface: surface,
      onSurface: textPrimary,
    );

    return ThemeData(
      useMaterial3: true,
      brightness: isDark ? Brightness.dark : Brightness.light,
      colorScheme: scheme,
      scaffoldBackgroundColor: backgroundBase,
      canvasColor: backgroundBase,
      cardColor: surface,
      dividerColor: border.withValues(alpha: isDark ? 0.45 : 0.7),
      appBarTheme: AppBarTheme(
        backgroundColor: backgroundBase,
        foregroundColor: textPrimary,
        elevation: 0,
        scrolledUnderElevation: 0,
        titleTextStyle: TextStyle(
          color: textPrimary,
          fontSize: 22,
          fontWeight: FontWeight.w700,
          letterSpacing: -0.3,
        ),
      ),
      inputDecorationTheme: InputDecorationTheme(
        filled: true,
        fillColor: surfaceElevated,
        labelStyle: TextStyle(color: textSecondary),
        hintStyle: TextStyle(color: textMuted),
        contentPadding: const EdgeInsets.symmetric(horizontal: 14, vertical: 12),
        border: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: border.withValues(alpha: 0.5)),
        ),
        enabledBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: border.withValues(alpha: 0.4)),
        ),
        focusedBorder: OutlineInputBorder(
          borderRadius: BorderRadius.circular(14),
          borderSide: BorderSide(color: accentPurple, width: 1.5),
        ),
      ),
      dialogTheme: DialogThemeData(
        backgroundColor: surfaceElevated,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(22)),
      ),
      bottomSheetTheme: BottomSheetThemeData(
        backgroundColor: surface,
        shape: const RoundedRectangleBorder(
          borderRadius: BorderRadius.vertical(top: Radius.circular(26)),
        ),
      ),
      snackBarTheme: SnackBarThemeData(
        backgroundColor: isDark ? surfaceElevated : textPrimary,
        contentTextStyle: TextStyle(color: isDark ? textPrimary : Colors.white),
        behavior: SnackBarBehavior.floating,
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
      ),
    );
  }
}
