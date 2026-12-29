import 'package:material_ui/material_ui.dart';
import '../theme/dayglass_theme.dart';

class NeuCard extends StatelessWidget {
  final Widget child;
  final EdgeInsetsGeometry padding;
  final EdgeInsetsGeometry margin;
  final double borderRadius;
  final VoidCallback? onTap;
  final bool elevated;
  final Color? color;

  const NeuCard({
    super.key,
    required this.child,
    this.padding = const EdgeInsets.all(14),
    this.margin = EdgeInsets.zero,
    this.borderRadius = 20,
    this.onTap,
    this.elevated = false,
    this.color,
  });

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    final bg = color ?? (elevated ? p.surfaceElevated : p.surface);
    final radius = BorderRadius.circular(borderRadius);

    final decoration = BoxDecoration(
      color: bg,
      borderRadius: radius,
      border: Border.all(
        color: p.isDark
            ? p.border.withValues(alpha: 0.35)
            : p.border.withValues(alpha: 0.75),
        width: 1,
      ),
      boxShadow: [
        BoxShadow(
          color: p.neuDarkShadow.withValues(alpha: p.isDark ? 0.65 : 0.72),
          offset: const Offset(4, 5),
          blurRadius: 10,
          spreadRadius: 0,
        ),
        BoxShadow(
          color: p.neuLightShadow.withValues(alpha: p.isDark ? 0.32 : 0.90),
          offset: const Offset(-3, -3),
          blurRadius: 8,
          spreadRadius: 0,
        ),
      ],
    );

    if (onTap == null) {
      return Container(
        margin: margin,
        padding: padding,
        decoration: decoration,
        child: child,
      );
    }

    return Container(
      margin: margin,
      decoration: decoration,
      child: Material(
        color: Colors.transparent,
        borderRadius: radius,
        child: InkWell(
          onTap: onTap,
          borderRadius: radius,
          child: Padding(padding: padding, child: child),
        ),
      ),
    );
  }
}

class NeuPill extends StatelessWidget {
  final String label;
  final bool selected;
  final VoidCallback onTap;
  final Color? accent;
  final IconData? icon;

  const NeuPill({
    super.key,
    required this.label,
    required this.selected,
    required this.onTap,
    this.accent,
    this.icon,
  });

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    final activeColor = accent ?? p.accentPurple;

    return InkWell(
      onTap: onTap,
      borderRadius: BorderRadius.circular(18),
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 160),
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8),
        decoration: BoxDecoration(
          color: selected ? activeColor : p.surface,
          borderRadius: BorderRadius.circular(18),
          border: Border.all(
            color: selected
                ? activeColor
                : p.border.withValues(alpha: p.isDark ? 0.4 : 0.7),
          ),
          boxShadow: selected
              ? [
                  BoxShadow(
                    color: activeColor.withValues(alpha: 0.35),
                    offset: const Offset(0, 3),
                    blurRadius: 8,
                  ),
                ]
              : [
                  BoxShadow(
                    color: p.neuDarkShadow.withValues(alpha: p.isDark ? 0.45 : 0.45),
                    offset: const Offset(2, 2),
                    blurRadius: 5,
                  ),
                  BoxShadow(
                    color: p.neuLightShadow.withValues(alpha: p.isDark ? 0.22 : 0.75),
                    offset: const Offset(-2, -2),
                    blurRadius: 5,
                  ),
                ],
        ),
        child: Row(
          mainAxisSize: MainAxisSize.min,
          children: [
            if (icon != null) ...[
              Icon(
                icon,
                size: 16,
                color: selected ? Colors.white : p.textSecondary,
              ),
              const SizedBox(width: 6),
            ],
            Text(
              label,
              style: TextStyle(
                color: selected ? Colors.white : p.textSecondary,
                fontSize: 13,
                fontWeight: selected ? FontWeight.w600 : FontWeight.w500,
              ),
            ),
          ],
        ),
      ),
    );
  }
}

class NeuSectionHeader extends StatelessWidget {
  final String title;
  final String? trailing;
  final VoidCallback? onTrailingTap;

  const NeuSectionHeader({
    super.key,
    required this.title,
    this.trailing,
    this.onTrailingTap,
  });

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    return Padding(
      padding: const EdgeInsets.only(top: 16, bottom: 8),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: [
          Text(
            title,
            style: TextStyle(
              color: p.textPrimary,
              fontSize: 16,
              fontWeight: FontWeight.w700,
            ),
          ),
          if (trailing != null)
            InkWell(
              onTap: onTrailingTap,
              borderRadius: BorderRadius.circular(10),
              child: Padding(
                padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 2),
                child: Text(
                  trailing!,
                  style: TextStyle(
                    color: p.accentPurple,
                    fontSize: 13,
                    fontWeight: FontWeight.w600,
                  ),
                ),
              ),
            ),
        ],
      ),
    );
  }
}

class NeuEmptyState extends StatelessWidget {
  final IconData icon;
  final String title;
  final String subtitle;

  const NeuEmptyState({
    super.key,
    required this.icon,
    required this.title,
    required this.subtitle,
  });

  @override
  Widget build(BuildContext context) {
    final p = DayglassPalette.of(context);
    return Center(
      child: Padding(
        padding: const EdgeInsets.all(28),
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            Icon(icon, size: 42, color: p.textMuted),
            const SizedBox(height: 12),
            Text(
              title,
              style: TextStyle(
                color: p.textPrimary,
                fontSize: 16,
                fontWeight: FontWeight.w600,
              ),
              textAlign: TextAlign.center,
            ),
            const SizedBox(height: 6),
            Text(
              subtitle,
              style: TextStyle(color: p.textMuted, fontSize: 13),
              textAlign: TextAlign.center,
            ),
          ],
        ),
      ),
    );
  }
}
