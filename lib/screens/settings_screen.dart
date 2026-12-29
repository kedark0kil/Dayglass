import 'dart:io';
import 'package:file_picker/file_picker.dart';
import 'package:material_ui/material_ui.dart';
import 'package:path_provider/path_provider.dart';
import 'package:share_plus/share_plus.dart';
import '../data/dayglass_store.dart';
import '../models/enums.dart';
import '../theme/dayglass_theme.dart';
import '../widgets/neumorphic_widgets.dart';

class SettingsScreen extends StatelessWidget {
  final DayglassStore store;
  const SettingsScreen({super.key, required this.store});

  Future<void> _shareTextFile(
    BuildContext context, {
    required String filename,
    required String content,
    required String subject,
  }) async {
    final dir = await getTemporaryDirectory();
    final file = File('${dir.path}/$filename');
    await file.writeAsString(content);
    await Share.shareXFiles([XFile(file.path)], subject: subject);
  }

  Future<void> _importBackup(BuildContext context) async {
    final result = await FilePicker.platform.pickFiles(
      type: FileType.custom,
      allowedExtensions: ['json'],
    );
    final path = result?.files.single.path;
    if (path == null) return;
    try {
      final raw = await File(path).readAsString();
      await store.restoreBackupJson(raw);
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Backup restored successfully.')),
      );
    } catch (e) {
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Restore failed: $e')),
      );
    }
  }

  Future<void> _importCsv(BuildContext context) async {
    final result = await FilePicker.platform.pickFiles(
      type: FileType.custom,
      allowedExtensions: ['csv'],
    );
    final path = result?.files.single.path;
    if (path == null) return;
    try {
      final raw = await File(path).readAsString();
      final count = await store.importExpensesCsv(raw);
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('Imported $count expense entries.')),
      );
    } catch (e) {
      if (!context.mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(content: Text('CSV import failed: $e')),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    return Scaffold(
      appBar: AppBar(title: const Text('Settings')),
      body: AnimatedBuilder(
        animation: store,
        builder: (ctx, _) => ListView(
          padding: const EdgeInsets.all(16),
          children: [
            NeuSectionHeader(title: 'Appearance'),
            NeuCard(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('Theme mode (Neumorphism)',
                      style: TextStyle(color: p.textPrimary, fontWeight: FontWeight.w600)),
                  const SizedBox(height: 10),
                  SegmentedButton<ThemeModeOption>(
                    segments: ThemeModeOption.values
                        .map((m) => ButtonSegment(
                              value: m,
                              label: Text(
                                m == ThemeModeOption.system ? 'System' : m.displayName,
                              ),
                            ))
                        .toList(),
                    selected: {store.prefs.themeMode},
                    onSelectionChanged: (s) => store.setThemeMode(s.first),
                  ),
                ],
              ),
            ),
            NeuSectionHeader(title: 'Regional & Formatting'),
            NeuCard(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text('Currency',
                      style: TextStyle(color: p.textPrimary, fontWeight: FontWeight.w600)),
                  const SizedBox(height: 8),
                  Wrap(
                    spacing: 8,
                    children: ['₹', '\$', '€', '£', '¥']
                        .map((sym) => NeuPill(
                              label: sym,
                              selected: store.prefs.currencySymbol == sym,
                              onTap: () => store.setCurrencySymbol(sym),
                            ))
                        .toList(),
                  ),
                  const SizedBox(height: 14),
                  Text('Week starts on',
                      style: TextStyle(color: p.textPrimary, fontWeight: FontWeight.w600)),
                  const SizedBox(height: 8),
                  SegmentedButton<WeekStartDay>(
                    segments: WeekStartDay.values
                        .map((d) => ButtonSegment(value: d, label: Text(d.displayName)))
                        .toList(),
                    selected: {store.prefs.weekStartDay},
                    onSelectionChanged: (s) => store.setWeekStartDay(s.first),
                  ),
                  const SizedBox(height: 14),
                  DropdownButtonFormField<DateFormatOption>(
                    initialValue: store.prefs.dateFormat,
                    decoration: const InputDecoration(labelText: 'Date format'),
                    items: DateFormatOption.values
                        .map((o) => DropdownMenuItem(value: o, child: Text(o.displayName)))
                        .toList(),
                    onChanged: (v) {
                      if (v != null) store.setDateFormat(v);
                    },
                  ),
                ],
              ),
            ),
            NeuSectionHeader(title: 'Local Backup & Export'),
            NeuCard(
              padding: EdgeInsets.zero,
              child: Column(
                children: [
                  ListTile(
                    leading: Icon(Icons.upload_file, color: p.accentPurple),
                    title: const Text('Export JSON backup'),
                    subtitle: const Text('Compatible with Android & iOS Dayglass'),
                    onTap: () => _shareTextFile(
                      context,
                      filename: 'dayglass-backup.json',
                      content: store.exportBackupJson(),
                      subject: 'Dayglass Backup (JSON)',
                    ),
                  ),
                  const Divider(height: 1),
                  ListTile(
                    leading: Icon(Icons.download, color: p.accentBlue),
                    title: const Text('Restore JSON backup'),
                    subtitle: const Text('Validates schema, amounts & duplicate IDs'),
                    onTap: () => _importBackup(context),
                  ),
                  const Divider(height: 1),
                  ListTile(
                    leading: Icon(Icons.table_chart_outlined, color: p.accentTeal),
                    title: const Text('Export expenses CSV'),
                    subtitle: const Text('Formula-injection protected'),
                    onTap: () => _shareTextFile(
                      context,
                      filename: 'dayglass-expenses.csv',
                      content: store.exportExpensesCsv(),
                      subject: 'Dayglass Expenses (CSV)',
                    ),
                  ),
                  const Divider(height: 1),
                  ListTile(
                    leading: Icon(Icons.file_open_outlined, color: p.statusSuccess),
                    title: const Text('Import expenses CSV'),
                    onTap: () => _importCsv(context),
                  ),
                ],
              ),
            ),
            NeuSectionHeader(title: 'Privacy & Data'),
            NeuCard(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      Icon(Icons.shield_outlined, color: p.statusSuccess, size: 20),
                      const SizedBox(width: 8),
                      Text('100% Offline • No Internet Permission',
                          style: TextStyle(
                              color: p.statusSuccess, fontWeight: FontWeight.w700)),
                    ],
                  ),
                  const SizedBox(height: 6),
                  Text(
                    'All tasks, expenses, goals, habits, ideas, and notes stay strictly in your local SQLite database on this device.',
                    style: TextStyle(color: p.textSecondary, fontSize: 12),
                  ),
                  const SizedBox(height: 12),
                  OutlinedButton.icon(
                    style: OutlinedButton.styleFrom(
                      foregroundColor: p.statusDanger,
                      side: BorderSide(color: p.statusDanger),
                    ),
                    icon: const Icon(Icons.delete_forever),
                    label: const Text('Clear all local data'),
                    onPressed: () async {
                      final confirmed = await showDialog<bool>(
                        context: context,
                        builder: (dctx) => AlertDialog(
                          title: const Text('Clear all data?'),
                          content: const Text(
                            'This permanently removes all local records on this device. Export a JSON backup first if needed.',
                          ),
                          actions: [
                            TextButton(
                                onPressed: () => Navigator.pop(dctx, false),
                                child: const Text('Cancel')),
                            FilledButton(
                              style: FilledButton.styleFrom(
                                  backgroundColor: p.statusDanger),
                              onPressed: () => Navigator.pop(dctx, true),
                              child: const Text('Clear all'),
                            ),
                          ],
                        ),
                      );
                      if (confirmed == true) {
                        await store.clearAllData();
                        if (!context.mounted) return;
                        ScaffoldMessenger.of(context).showSnackBar(
                          const SnackBar(content: Text('All local data cleared.')),
                        );
                      }
                    },
                  ),
                ],
              ),
            ),
            const SizedBox(height: 18),
            Center(
              child: Text(
                'Dayglass Flutter v1.6.1',
                style: TextStyle(color: p.textMuted, fontSize: 12),
              ),
            ),
          ],
        ),
      ),
    );
  }
}
