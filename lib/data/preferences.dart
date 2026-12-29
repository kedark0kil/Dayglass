import 'package:shared_preferences/shared_preferences.dart';
import '../models/enums.dart';

class DayglassPreferences {
  static const _kThemeMode = 'theme_mode';
  static const _kCurrencySymbol = 'currency_symbol';
  static const _kWeekStart = 'week_start_day';
  static const _kDateFormat = 'date_format';

  ThemeModeOption themeMode;
  String currencySymbol;
  WeekStartDay weekStartDay;
  DateFormatOption dateFormat;

  DayglassPreferences({
    this.themeMode = ThemeModeOption.system,
    this.currencySymbol = '₹',
    this.weekStartDay = WeekStartDay.monday,
    this.dateFormat = DateFormatOption.mmmDYyyy,
  });

  static Future<DayglassPreferences> load() async {
    final prefs = await SharedPreferences.getInstance();
    return DayglassPreferences(
      themeMode: ThemeModeOption.fromString(prefs.getString(_kThemeMode) ?? 'SYSTEM'),
      currencySymbol: prefs.getString(_kCurrencySymbol) ?? '₹',
      weekStartDay: WeekStartDay.fromString(prefs.getString(_kWeekStart) ?? 'MONDAY'),
      dateFormat: DateFormatOption.fromString(prefs.getString(_kDateFormat) ?? 'MMM_D_YYYY'),
    );
  }

  Future<void> setThemeMode(ThemeModeOption value) async {
    themeMode = value;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_kThemeMode, value.storageKey);
  }

  Future<void> setCurrencySymbol(String value) async {
    currencySymbol = value;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_kCurrencySymbol, value);
  }

  Future<void> setWeekStartDay(WeekStartDay value) async {
    weekStartDay = value;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_kWeekStart, value.storageKey);
  }

  Future<void> setDateFormat(DateFormatOption value) async {
    dateFormat = value;
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_kDateFormat, value.storageKey);
  }
}
